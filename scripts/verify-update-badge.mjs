import fs from 'node:fs';import vm from 'node:vm';import assert from 'node:assert/strict';
const source=fs.readFileSync('macos/ui/client.js','utf8');let response={available:true,version:'1.36.7'},inserted='',removed=0,calls=0;
const ctx=vm.createContext({escapeHTML:String,nativeHandler:()=>true,nativeRequest:async()=>{calls++;if(response instanceof Error)throw response;return response;},app:{querySelectorAll:()=>[{remove:()=>removed++}],querySelector:()=>({insertAdjacentHTML:(_,html)=>inserted=html})}});
vm.runInContext("let clientUpdateStatus={available:false,version:''},checkingClientUpdate=false;"+source.slice(source.indexOf('function updateBadgeMarkup()'),source.lastIndexOf('if(nativeHandler()){checkClientUpdate()')),ctx);
assert.equal(vm.runInContext('updateBadgeMarkup()',ctx),'');await vm.runInContext('checkClientUpdate()',ctx);assert.match(inserted,/1\.36\.7 available/);assert.match(inserted,/client-update-dot/);
response=new Error('offline');await vm.runInContext('checkClientUpdate()',ctx);assert.match(vm.runInContext('updateBadgeMarkup()',ctx),/1\.36\.7 available/);
response={available:false,version:'1.36.6'};await vm.runInContext('checkClientUpdate()',ctx);assert.equal(inserted,'');
response={available:true,version:'<bad>'};await vm.runInContext('checkClientUpdate()',ctx);assert.equal(vm.runInContext('updateBadgeMarkup()',ctx),'');
assert.equal(calls,4);assert.equal(removed,3);console.log('PASS: update dot appears only for newer releases, clears when current, rejects malformed metadata and retains known status offline.');
