import Screen from '../src/Screen';import {api} from '../src/api';
export default function Page(){return <Screen title={"Clientes"} description={"Gestão de clientes será ligada às rotas comerciais importadas do sistemaVendas original."} fields={[]} actionLabel={"Consultar"} onAction={(values:any)=>'A rota de clientes aguarda importação do Lacoste.zip original.'}/>;}
