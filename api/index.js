import { createHmac, timingSafeEqual } from 'node:crypto';
import { readFileSync } from 'node:fs';
import ejs from 'ejs';
import pg from 'pg';

const templates = new Map();
const fields = ['studentName','email','phone','dob','gender','address','qualification','course'];
const columns = 'student_name,email,phone,dob,gender,address,qualification,course';
const select = 'SELECT id,student_name AS "studentName",email,phone,dob::text,gender,address,qualification,course,admission_date::text AS "admissionDate" FROM admissions';
let pool;
let initialized;
async function database() {
  const connectionString = process.env.DATABASE_URL || process.env.POSTGRES_URL;
  if (!connectionString) throw Object.assign(new Error('Missing database URL'), {code:'DATABASE_URL_MISSING'});
  pool ??= new pg.Pool({connectionString, max: 3, connectionTimeoutMillis: 5000});
  initialized ??= initialize(pool).catch(err => { initialized = null; throw err; });
  await initialized;
  return pool;
}

async function initialize(db) {
  await db.query(`CREATE TABLE IF NOT EXISTS admissions (
    id SERIAL PRIMARY KEY, student_name VARCHAR(100) NOT NULL, email VARCHAR(254) UNIQUE NOT NULL,
    phone VARCHAR(10) NOT NULL, dob DATE NOT NULL, gender VARCHAR(80) NOT NULL,
    address VARCHAR(500) NOT NULL, qualification VARCHAR(80) NOT NULL,
    course VARCHAR(150) NOT NULL, admission_date DATE DEFAULT CURRENT_DATE NOT NULL)`);
}

function validate(student) {
  const errors = {};
  const limits = [100,254,10,10,80,500,80,150];
  fields.forEach((key,i) => {
    if (!student[key] || student[key].length > limits[i]) errors[key] = 'Please enter a valid value';
  });
  if (!validEmail(student.email)) errors.email = 'Enter a valid email';
  if (!/^\d{10}$/.test(student.phone)) errors.phone = 'Enter a 10-digit number';
  const date = new Date(student.dob);
  if (!/^\d{4}-\d\d-\d\d$/.test(student.dob) || isNaN(date) ||
      date.toISOString().slice(0,10) !== student.dob || date > new Date()) errors.dob = 'Enter a valid birth date';
  return errors;
}
const validEmail = email => email.length <= 254 && /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email);
const equal = (a,b) => Buffer.byteLength(a) === Buffer.byteLength(b) && timingSafeEqual(Buffer.from(a),Buffer.from(b));

async function handle(req,res,getDb) {
  res.setHeader('Cache-Control','private, no-store');
  res.setHeader('X-Frame-Options','DENY');
  const url = new URL(req.url,'https://localhost');
  const route = req.query?.route ?? url.searchParams.get('route') ?? url.pathname.slice(1);
  const post = req.method === 'POST';
  const send = (code,text) => { res.statusCode = code; res.end(text); };
  const redirect = path => { res.setHeader('Location',path); send(303,''); };
  const render = (name,data={},status=200) => {
    if (!templates.has(name)) templates.set(name, ejs.compile(readFileSync('views/'+name+'.ejs','utf8')));
    const html = templates.get(name)({error:'',errors:{},email:'',...data});
    res.setHeader('Content-Type','text/html; charset=utf-8');
    send(status,html);
  };
  if (!['GET','HEAD','POST'].includes(req.method)) return send(405,'Method not allowed');
  if (post && (req.headers['sec-fetch-site'] === 'cross-site' ||
      (req.headers.origin && new URL(req.headers.origin).host !== req.headers.host))) return send(403,'Forbidden');
  const body = req.body || {};
  const input = key => typeof body[key] === 'string' ? body[key].trim() : '';
  const cookie = name => (req.headers.cookie || '').split(/;\s*/).find(v=>v.startsWith(name+'='))?.slice(name.length+1) || '';
  const set = (name,value) => res.setHeader('Set-Cookie',name+'='+value+'; Path=/; Max-Age='+(value?3600:0)+'; Secure; HttpOnly; SameSite=Lax');
  const email = Buffer.from(cookie('student'),'base64url').toString();
  if (!route || route === 'login') {
    if (!post) return validEmail(email) ? redirect('/admission') : render('index');
    if (!validEmail(input('email'))) return render('index',{error:'Enter a valid email address'});
    set('student',Buffer.from(input('email')).toString('base64url'));
    return redirect('/admission');
  }
  if (route === 'logout' || route === 'admin/logout') {
    set(route === 'logout'?'student':'admin','');
    return redirect(route === 'logout'?'/login':'/admin/login');
  }
  if (route === 'success') return render('success');
  if (route === 'admission') {
    if (!validEmail(email)) return redirect('/login');
    if (!post) return render('admission-form',{student:{email}});
  } else {
    if (route !== 'admin' && !String(route).startsWith('admin/')) return send(404,'Not found');
    const secret = process.env.ADMIN_PASSWORD;
    const token = expiry => expiry+'.'+createHmac('sha256',secret).update('admin:'+expiry).digest('base64url');
    if (route === 'admin/login') {
      if (!post) return render('admin-login');
      if (!secret) return render('admin-login',{error:'Admin access has not been configured.'});
      if (input('username') !== (process.env.ADMIN_USERNAME || 'admin') ||
          !equal(String(body.password || ''),secret)) return render('admin-login',{error:'Invalid username or password'});
      set('admin',token(Date.now()+3600000));
      return redirect('/admin/dashboard');
    }
    const expiry = Number(cookie('admin').split('.')[0]);
    if (!secret || !(expiry>Date.now()) || !equal(cookie('admin'),token(expiry))) return redirect('/admin/login');
  }

  const match = /^admin\/students\/(edit|update|delete)\/(\d+)$/.exec(route);
  const id = match?.[2];
  if (post && (route === 'admission' || match?.[1] === 'update')) {
    const student = Object.fromEntries(fields.map(key=>[key,input(key)]));
    student.email = student.email.toLowerCase();
    student.id = id;
    const errors = validate(student);
    const retry = () => render(id?'edit-student':'admission-form',{student,errors});
    if (Object.keys(errors).length) return retry();
    const values = fields.map(key=>student[key]);
    try {
      const db = await getDb();
      if (id) {
        const result = await db.query('UPDATE admissions SET ('+columns+')=($1,$2,$3,$4,$5,$6,$7,$8) WHERE id=$9 RETURNING id',[...values,id]);
        if (!result.rows.length) return send(404,'Student not found');
      } else await db.query('INSERT INTO admissions ('+columns+') VALUES ($1,$2,$3,$4,$5,$6,$7,$8)',values);
    } catch (error) {
      if (error.code !== '23505') {
        console.error('Admission save failed',error.code || error.name);
        return render(id?'edit-student':'admission-form',{
          student,errors,error:'We could not confirm your submission. Your entries are still here. Please try again later.'
        },503);
      }
      errors.email = 'This email is already registered';
      return retry();
    }
    return redirect(id?'/admin/dashboard':'/success');
  }
  const db = await getDb();
  if (match?.[1] === 'delete' && post) {
    await db.query('DELETE FROM admissions WHERE id=$1',[id]);
    return redirect('/admin/dashboard');
  }
  if (match?.[1] === 'edit' && !post) {
    const {rows} = await db.query(select+' WHERE id=$1',[id]);
    return rows.length ? render('edit-student',{student:rows[0]}) : send(404,'Student not found');
  }
  if (route === 'admin' || route === 'admin/dashboard') {
    const keyword = String(req.query?.keyword ?? url.searchParams.get('keyword') ?? '').slice(0,254);
    const {rows} = await db.query(select+' WHERE student_name ILIKE $1 OR email ILIKE $1 ORDER BY id DESC',['%'+keyword+'%']);
    const total = await db.query('SELECT count(*) AS count FROM admissions');
    return render('student-list',{keyword,students:rows,totalStudents:total.rows[0].count});
  }
  if (route === 'admin/students/export') {
    const {default: Excel} = await import('exceljs');
    const workbook = new Excel.Workbook();
    const sheet = workbook.addWorksheet('Student Admissions');
    sheet.addRow(['ID','Student Name','Email','Phone','Date of Birth','Gender','Address','Qualification','Course','Admission Date']).font = {bold:true};
    const {rows} = await db.query(select+' ORDER BY id');
    for (const s of rows) sheet.addRow([s.id,...fields.map(key=>s[key]),s.admissionDate]);
    const file = await workbook.xlsx.writeBuffer();
    res.setHeader('Content-Type','application/vnd.openxmlformats-officedocument.spreadsheetml.sheet');
    res.setHeader('Content-Disposition','attachment; filename="student-admissions.xlsx"');
    return send(200,file);
  }
  send(404,'Not found');
}

export {handle,initialize};
export default async function handler(req,res) {
  try { await handle(req,res,database); }
  catch (err) {
    console.error('Admission request failed',err.code || err.name);
    res.statusCode = 503;
    res.end('Service temporarily unavailable. Please try again later.');
  }
}
