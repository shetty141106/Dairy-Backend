import React from 'react';
import {Alert, ActivityIndicator} from 'react-native';
import {router, useFocusEffect, type Href} from 'expo-router';
import {Page, Card, Line, Button, Field} from '../../components/Screen';
import {api, auth, errorMessage} from '../../lib/api';

type ProfileData = {
  fullName: string;
  phone: string;
  email?: string | null;
  customerCode?: string;
  status?: string;
};

export default function Profile() {
  const [profile, setProfile] = React.useState<ProfileData | null>(null);
  const [fullName, setFullName] = React.useState('');
  const [email, setEmail] = React.useState('');
  const [loading, setLoading] = React.useState(true);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState(false);
  const [error, setError] = React.useState('');

  const load = React.useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const {data} = await api.get<ProfileData>('/customer/me');
      setProfile(data);
      setFullName(data.fullName ?? '');
      setEmail(data.email ?? '');
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(React.useCallback(() => { void load(); }, [load]));

  const save = async () => {
    const name = fullName.trim();
    const mail = email.trim();
    if (!name) {
      setError('Full name is required.');
      return;
    }
    if (mail && !/^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$/.test(mail)) {
      setError('Enter a valid email address.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      const {data} = await api.put<ProfileData>('/customer/me', {fullName: name, email: mail || null});
      setProfile(data);
      setFullName(data.fullName ?? name);
      setEmail(data.email ?? '');
      setEditing(false);
      Alert.alert('Profile updated', 'Your details have been saved.');
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const signOut = () => Alert.alert('Sign out?', 'You will need to sign in again to access DairyOS.', [
    {text: 'Cancel', style: 'cancel'},
    {text: 'Sign out', style: 'destructive', onPress: () => void auth.logout().finally(() => router.replace('/login' as Href))},
  ]);

  return (
    <Page title="Your profile">
      {loading && !profile ? <ActivityIndicator /> : null}
      {error ? <Card><Line>{error}</Line><Button title="Try again" onPress={() => void load()} /></Card> : null}
      {profile ? <>
        <Card>
          <Line>Customer details</Line>
          {editing ? <>
            <Line>Full name</Line>
            <Field value={fullName} onChangeText={setFullName} placeholder="Your full name" />
            <Line>Email address</Line>
            <Field value={email} onChangeText={setEmail} placeholder="Email address (optional)" />
            <Line>Mobile number: {profile.phone}</Line>
            <Button title={saving ? 'Saving…' : 'Save changes'} onPress={() => void save()} />
            <Button title="Discard changes" onPress={() => {setFullName(profile.fullName);setEmail(profile.email ?? '');setEditing(false);setError('');}} />
          </> : <>
            <Line>{profile.fullName}</Line>
            <Line>{profile.phone}</Line>
            <Line>{profile.email || 'No email added'}</Line>
            {profile.customerCode ? <Line>Customer ID: {profile.customerCode}</Line> : null}
            <Button title="Edit profile" onPress={() => {setEditing(true);setError('');}} />
          </>}
        </Card>
        <Card>
          <Line>Account</Line>
          <Button title="Delivery addresses" onPress={() => router.push('/addresses' as Href)} />
          <Button title="Wallet & invoices" onPress={() => router.push('/billing' as Href)} />
          <Button title="Sign out" onPress={signOut} />
        </Card>
      </> : null}
      <Button title="Refresh profile" onPress={() => void load()} />
    </Page>
  );
}
