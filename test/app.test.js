import { test } from 'node:test';
import assert from 'node:assert/strict';
import { PGlite } from '@electric-sql/pglite';
import { handle, initialize } from '../api/index.js';

test('student and admin workflows', async t => {
  const db = new PGlite();
  t.after(()=>db.close());
  await initialize(db);
  process.env.ADMIN_PASSWORD = 'test-only-secret';
  const headers = {};
  async function visit(route,body,status=200,keyword='') {
    let output;
    const res = {
      setHeader(k,v) { if (k==='Set-Cookie') headers.cookie=v.split(';')[0]; },
      end(data) { output=data; }
    };
    await handle({url:'/',query:{route,keyword},method:body?'POST':'GET',headers,body},res,async()=>db);
    assert.equal(res.statusCode,status,route);
    return output;
  }
  assert.match(await visit('login'),/Student Login/);
  await visit('admin/dashboard',null,303);
  const student={email:'test@example.org',studentName:'A <B>',phone:'0123456789',dob:'2001-01-02',gender:'Male',qualification:'UG',course:'MBA',address:'Test'};
  await visit('login',student,303);
  assert.match(await visit('admission'),/test@example.org/);
  assert.match(await visit('admission',{...student,phone:'1'}),/10-digit/);
  await visit('admission',student,303);
  await visit('success');
  assert.match(await visit('admission',student),/already registered/);
  await visit('admin/login');
  await visit('admin/login',{username:'admin',password:process.env.ADMIN_PASSWORD},303);
  assert.match(await visit('admin/dashboard'),/A &lt;B&gt;/);
  assert.match(await visit('admin/dashboard',null,200,'other'),/No student applications/);
  assert.match(await visit('admin/students/edit/1'),/2001-01-02/);
  await visit('admin/students/update/1',{...student,studentName:'Updated'},303);
  assert.match(await visit('admin/dashboard'),/Updated/);
  assert.equal((await visit('admin/students/export')).slice(0,2).toString(),'PK');
  await visit('admin/students/delete/1',{},303);
  assert.match(await visit('admin/dashboard'),/No student applications/);
});
