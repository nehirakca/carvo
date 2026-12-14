const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
require('dotenv').config({ path: path.join(__dirname, '..', '.env') });

const action = process.argv[2] || 'generate'; // 'generate' | 'push'
const dbUrl = (process.env.DATABASE_URL || '').trim();
const directUrl = (process.env.DIRECT_URL || '').trim();
const isPostgres = dbUrl.startsWith('postgres://') || dbUrl.startsWith('postgresql://');

const prismaDir = path.join(__dirname, '..', 'prisma');
const baseSchemaPath = path.join(prismaDir, 'schema.prisma');
const activeSchemaPath = path.join(prismaDir, 'schema.active.prisma');

let schemaToUse = baseSchemaPath;

if (isPostgres) {
  let schema = fs.readFileSync(baseSchemaPath, 'utf8');
  const dsReplacement = directUrl
    ? `datasource db {\n  provider  = "postgresql"\n  url       = env("DATABASE_URL")\n  directUrl = env("DIRECT_URL")\n}`
    : `datasource db {\n  provider = "postgresql"\n  url      = env("DATABASE_URL")\n}`;

  schema = schema.replace(/datasource\s+db\s*\{[\s\S]*?\}/m, dsReplacement);
  fs.writeFileSync(activeSchemaPath, schema, 'utf8');
  schemaToUse = activeSchemaPath;
  console.log(`[prepare-prisma] PostgreSQL (Supabase) modu aktif -> ${path.basename(activeSchemaPath)}`);
} else {
  console.log('[prepare-prisma] Yerel SQLite modu aktif -> schema.prisma');
}

const cmd =
  action === 'push'
    ? `npx prisma db push --schema="${schemaToUse}" --skip-generate`
    : `npx prisma generate --schema="${schemaToUse}"`;

console.log(`[prepare-prisma] Çalıştırılıyor: ${cmd}`);
execSync(cmd, { stdio: 'inherit', cwd: path.join(__dirname, '..') });
