import { mkdir, readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const projectRoot = path.resolve(__dirname, '..');
const envPath = path.join(projectRoot, '.env');
const dataDir = path.join(projectRoot, 'data');
const outputPath = path.join(dataDir, 'bootstrap-users.json');

const env = {
  ...parseDotEnv(await readFile(envPath, 'utf8')),
  ...process.env
};

const requestedKeys = parseRequestedKeys(process.argv.slice(2));

const firebaseApiKey = env.FIREBASE_WEB_API_KEY;
if (!firebaseApiKey) {
  throw new Error('FIREBASE_WEB_API_KEY no esta definido en ../backend-java/.env');
}

const demoPassword = '123456';

const ferreteriaUsers = Array.from({ length: 20 }, (_, index) => {
  const number = String(index + 1).padStart(2, '0');
  const communes = ['Santiago','Maipu','La Florida','Nunoa','Providencia','Las Condes','Penalolen','Puente Alto','San Miguel','La Cisterna','Quilicura','Huechuraba','Recoleta','Independencia','Pudahuel','Cerrillos','Estacion Central','Macul','La Reina','San Bernardo'];
  const comuna = communes[index];
  return {
    key: 'ferreteria' + number,
    rol: 'ferreteria',
    nombre: 'Ferreteria Demo ' + comuna,
    correo: 'ferreteria' + number + '@demo.cl',
    password: demoPassword,
    telefono: '+56900000000',
    ciudad: 'Santiago',
    comuna,
    direccion: comuna,
    planSuscripcion: 'demo',
    estadoCuenta: 'activo',
    nombreComercial: 'Ferreteria Demo ' + comuna,
    rut: '',
    estadoFerreteria: 'activo'
  };
});

const users = [
  {
    key: 'admin',
    rol: 'admin',
    nombre: 'Admin Demo CotizApp',
    correo: 'admin@demo.cl',
    password: demoPassword,
    telefono: '+56900000000',
    ciudad: 'Santiago',
    comuna: 'Santiago',
    direccion: 'Santiago',
    planSuscripcion: 'demo',
    estadoCuenta: 'activo'
  },
  {
    key: 'maestro',
    rol: 'maestro',
    nombre: 'Maestro Demo',
    correo: 'maestro@demo.cl',
    password: demoPassword,
    telefono: '+56900000000',
    ciudad: 'Santiago',
    comuna: 'Santiago',
    direccion: 'Santiago',
    planSuscripcion: 'demo',
    estadoCuenta: 'activo'
  },
  ...ferreteriaUsers
];

const selectedUsers = requestedKeys.size === 0
  ? users
  : users.filter((user) => requestedKeys.has(user.key));

if (selectedUsers.length === 0) {
  throw new Error(`No hay usuarios bootstrap para la seleccion: ${Array.from(requestedKeys).join(', ')}`);
}

const firebaseResults = [];
for (const user of selectedUsers) {
  const result = await ensureFirebaseUser(firebaseApiKey, user);
  firebaseResults.push(result);
}

await mkdir(dataDir, { recursive: true });
const existingUsers = await readExistingBootstrapUsers(outputPath);
const mergedUsers = new Map(existingUsers.map((user) => [user.correo.toLowerCase(), user]));
for (const user of selectedUsers) {
  const { key, ...serializable } = user;
  mergedUsers.set(user.correo.toLowerCase(), serializable);
}

await writeFile(
  outputPath,
  JSON.stringify(
    {
      generatedAt: new Date().toISOString(),
      users: Array.from(mergedUsers.values())
    },
    null,
    2
  ) + '\n',
  'utf8'
);

console.log(`Archivo generado: ${outputPath}`);
for (const user of selectedUsers) {
  console.log(`${user.rol}: ${user.correo} / ${user.password}`);
}
for (const item of firebaseResults) {
  console.log(`Firebase ${item.status}: ${item.email} (${item.uid})`);
}

async function ensureFirebaseUser(apiKey, user) {
  try {
    const signUp = await firebasePost(apiKey, 'accounts:signUp', {
      email: user.correo,
      password: user.password,
      returnSecureToken: true
    });

    await updateDisplayName(apiKey, signUp.idToken, user.nombre);
    return { status: 'created', email: user.correo, uid: signUp.localId };
  } catch (error) {
    if (error.code !== 'EMAIL_EXISTS') {
      throw error;
    }

    try {
      const signIn = await firebasePost(apiKey, 'accounts:signInWithPassword', {
        email: user.correo,
        password: user.password,
        returnSecureToken: true
      });

      await updateDisplayName(apiKey, signIn.idToken, user.nombre);
      return { status: 'existing', email: user.correo, uid: signIn.localId };
    } catch (signInError) {
      if (signInError.code !== 'INVALID_LOGIN_CREDENTIALS') {
        throw signInError;
      }

      return {
        status: 'existing-password-unknown',
        email: user.correo,
        uid: 'unknown'
      };
    }
  }
}

async function updateDisplayName(apiKey, idToken, displayName) {
  if (!idToken || !displayName) {
    return;
  }

  await firebasePost(apiKey, 'accounts:update', {
    idToken,
    displayName,
    returnSecureToken: true
  });
}

async function firebasePost(apiKey, pathName, payload) {
  const response = await fetch(`https://identitytoolkit.googleapis.com/v1/${pathName}?key=${apiKey}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(payload)
  });

  const data = await response.json();
  if (response.ok) {
    return data;
  }

  const message = typeof data?.error?.message === 'string' ? data.error.message : 'FIREBASE_ERROR';
  const error = new Error(message);
  error.code = message.split(' : ', 1)[0];
  throw error;
}

function parseDotEnv(content) {
  const output = {};
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) {
      continue;
    }
    const separator = line.indexOf('=');
    if (separator === -1) {
      continue;
    }
    const key = line.slice(0, separator).trim();
    const value = stripWrappingQuotes(line.slice(separator + 1).trim());
    output[key] = value;
  }
  return output;
}

function stripWrappingQuotes(value) {
  if (value.length >= 2) {
    const startsWithDouble = value.startsWith('"') && value.endsWith('"');
    const startsWithSingle = value.startsWith("'") && value.endsWith("'");
    if (startsWithDouble || startsWithSingle) {
      return value.slice(1, -1);
    }
  }
  return value;
}

function parseRequestedKeys(args) {
  const output = new Set();
  for (const raw of args) {
    const value = raw.startsWith('--only=') ? raw.slice('--only='.length) : raw;
    if (!value) {
      continue;
    }
    output.add(value.trim().toLowerCase());
  }
  return output;
}

async function readExistingBootstrapUsers(filePath) {
  try {
    const raw = await readFile(filePath, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed?.users) ? parsed.users : [];
  } catch (error) {
    if (error && typeof error === 'object' && 'code' in error && error.code === 'ENOENT') {
      return [];
    }
    throw error;
  }
}
