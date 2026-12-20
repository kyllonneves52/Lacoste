import Screen from '../src/Screen';import {api} from '../src/api';
export default function Page(){return <Screen title={'Estado do dispositivo'} description={'Estado do Android registado na API central.'} fields={[]} actionLabel={'Enviar heartbeat e consultar'} onAction={async()=>({heartbeat:await api.heartbeat(),profile:await api.profile()})}/>;}
