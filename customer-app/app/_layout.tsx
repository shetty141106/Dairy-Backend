import React from 'react';
import { Stack, useRouter, useSegments, type Href } from 'expo-router';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ActivityIndicator, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { restoreSession, subscribeToAuthChanges } from '../lib/api';

const client = new QueryClient();

export default function Root() {
  const router = useRouter();
  const segments = useSegments();
  const [ready, setReady] = React.useState(false);
  const [authenticated, setAuthenticated] = React.useState(false);

  React.useEffect(() => {
    let active = true;

    // Keep the route guard in sync with successful login, token refresh,
    // and logout operations performed anywhere in the app.
    const unsubscribe = subscribeToAuthChanges(isAuthenticated => {
      if (active) setAuthenticated(isAuthenticated);
    });

    void restoreSession()
      .then(valid => {
        if (active) {
          setAuthenticated(valid);
          setReady(true);
        }
      })
      .catch(() => {
        // A SecureStore/bootstrap error should not crash the app or erase tokens.
        if (active) {
          setAuthenticated(true);
          setReady(true);
        }
      });

    return () => {
      active = false;
      unsubscribe();
    };
  }, []);

  React.useEffect(() => {
    if (!ready) return;
    const firstSegment = (segments as string[])[0];

    if (!authenticated && firstSegment !== 'login') {
      router.replace('/login' as Href);
    } else if (authenticated && firstSegment === 'login') {
      router.replace('/(tabs)' as Href);
    }
  }, [ready, authenticated, segments.join('/')]);

  if (!ready) {
    return (
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: '#f5f3eb' }}>
        <ActivityIndicator size="large" color="#18543b" />
      </View>
    );
  }

  return (
    <QueryClientProvider client={client}>
      <StatusBar style="dark" />
      <Stack screenOptions={{ headerShown: false }} />
    </QueryClientProvider>
  );
}
