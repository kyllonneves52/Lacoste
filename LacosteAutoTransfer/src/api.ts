import AsyncStorage from '@react-native-async-storage/async-storage';
export const API_BASE_URL='http://fi19.bot-hosting.cloud:25544';
async function config(){const [base,token,id]=await AsyncStorage.multiGet(['api_url','device_token','device_id']);return {base:API_BASE_URL,token:token[1]||'',id:id[1]||''};}
async function request(path:string,method='GET',body?:unknown){const c=await config();if(!c.token)throw new Error('Configure o token DEVICE nas Configurações.');const r=await fetch(c.base+path,{method,headers:{'Content-Type':'application/json',Authorization:`Bearer ${c.token}`,'X-Device-ID':c.id},body:body===undefined?undefined:JSON.stringify(body)});const data=await r.json().catch(()=>({}));if(!r.ok)throw new Error(data.message||data.error||`HTTP ${r.status}`);return data;}
export const api={
 enrollDevice:async(deviceId:string)=>{const c=await config();const base=c.base||API_BASE_URL;if(!base)throw new Error('Informe primeiro o endereço da API.');const r=await fetch(base+'/v1/device/enroll',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({device_id:deviceId})});const d=await r.json().catch(()=>({}));if(!r.ok)throw new Error(d.message||`HTTP ${r.status}`);await AsyncStorage.setItem('device_id',deviceId);return d;},
 activateDevice:async(token:string)=>{const c=await config();if(!c.id)throw new Error('ID Android não encontrado.');await AsyncStorage.setItem('device_token',token.trim());try{const status=await api.licenseStatus();if(status.status!=='approved'&&status.license?.status!=='approved')throw new Error('Este token ainda não tem uma autorização ativa.');await api.heartbeat();return status;}catch(e){await AsyncStorage.removeItem('device_token');throw e;}},
 health:async()=>{const c=await config();const r=await fetch(c.base+'/health');const d=await r.json();if(!r.ok)throw new Error(d.message||`HTTP ${r.status}`);return d;},
 saveDeviceConfig:async(id:string,token:string,base?:string)=>{const values:[string,string][]=[['device_id',id.trim()],['device_token',token.trim()]];if(base?.trim())values.push(['api_url',base.trim().replace(/\/$/,'')]);await AsyncStorage.multiSet(values);return api.licenseStatus();},
 registerDevice:async()=>{const c=await config();if(!c.id)throw new Error('ID do dispositivo não configurado.');const result=await request('/v1/device/register','POST',{id:c.id,name:'VENDA AUTO '+c.id,metadata:{platform:'android',app:'VENDA AUTO'}});if(result.device_token)await AsyncStorage.setItem('device_token',result.device_token);return result;},
 heartbeat:async()=>{const c=await config();return request('/v1/device/heartbeat','POST',{device_id:c.id});},
 profile:async()=>{const c=await config();return request('/v1/device/profile?device_id='+encodeURIComponent(c.id));},
 orders:async()=>{const c=await config();return request(`/v1/device/orders?device_id=${encodeURIComponent(c.id)}`);},
 devices:async()=>api.profile(),
 createOrder:(body:any)=>request('/v1/app/orders','POST',body),
 history:async(phone:string)=>request(`/v1/device/history/${encodeURIComponent(phone)}`),
 nextTask:async()=>{const c=await config();return request(`/v1/tasks/next?device_id=${encodeURIComponent(c.id)}`);},
 submitResult:async(id:string,status:string,result:any)=>{const c=await config();return request(`/v1/tasks/${encodeURIComponent(id)}/result`,'POST',{status,result,device_id:c.id});},
 reportSims:async(sims:any[])=>{const c=await config();return request('/v1/device/sims/report','POST',{device_id:c.id,sims});},
 requestLicense:async(licenseKey:string,model='Android',deviceRole='auto')=>{const c=await config();return request('/v1/device/license/request','POST',{device_id:c.id,license_key:licenseKey,model,device_role:deviceRole});},
 licenseStatus:async()=>{const c=await config();return request('/v1/device/license/status?device_id='+encodeURIComponent(c.id));},
 profits:async()=>request('/v1/device/profits'),saveProfit:async(mb:number,profitMt:number)=>request('/v1/device/profit-config','POST',{mb,profitMt}),
  registerSmsDevice:async()=>{const r=await request('/v1/device/sms/register','POST',{});if(r.token)await AsyncStorage.setItem('sms_token',r.token);return r;},
  searchReceipt:async(reference:string)=>request('/v1/device/receipts/'+encodeURIComponent(reference)),
};
