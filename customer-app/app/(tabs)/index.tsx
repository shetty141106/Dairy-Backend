import {Live,Card,Line} from '../../components/Screen';
export default function Home(){return <Live title="Good morning" path="/customer/me" render={x=><Card><Line>Welcome, {x.fullName}</Line><Line>Fresh dairy delivered to your doorstep.</Line><Line>Customer ID: {x.customerCode}</Line></Card>}/>;}
