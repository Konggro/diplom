// Хөгжүүлэлтийн үед төслийн хавтас дотор PostgreSQL ажиллуулна (суулгах шаардлагагүй).
// Ажиллуулах: npm run db  (терминалыг нээлттэй үлдээнэ, Ctrl+C дарж зогсооно)
import EmbeddedPostgres from "embedded-postgres";
import { existsSync } from "node:fs";
import path from "node:path";

const dir = path.resolve(process.cwd(), ".pgdata");
const port = Number(process.env.DEV_DB_PORT ?? 5433);

async function main() {
  const pg = new EmbeddedPostgres({
    databaseDir: dir,
    user: "postgres",
    password: "postgres",
    port,
    persistent: true,
    autoRehydrateSymlinks: true,
    initdbFlags: ["--encoding=UTF8", "--locale=C"],
  });
  const fresh = !existsSync(path.join(dir, "PG_VERSION"));
  if (fresh) await pg.initialise();
  await pg.start();
  if (fresh) await pg.createDatabase("reviewdb");
  console.log(`PostgreSQL ажиллаж байна: postgresql://postgres:postgres@localhost:${port}/reviewdb`);
  const stop = async () => {
    await pg.stop();
    process.exit(0);
  };
  process.on("SIGINT", stop);
  process.on("SIGTERM", stop);
  setInterval(() => {}, 1 << 30);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
