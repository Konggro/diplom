# Ажил олгогчийн үнэлгээний систем

Дипломын ажлын систем: Монголын ажил олгогчдыг ажилтнууд нэрээ нууцлан үнэлэх вэб сайт.
Гурван давхаргат бүтэцтэй:

```
Хөтөч ──► web/  Next.js 16 (React, TypeScript, Tailwind CSS)   клиент тал, http://localhost:3000
              │  REST (JSON), Authorization: Bearer <JWT>
              ▼
          api/  Spring Boot 4 (Java 25, Spring Security, JPA)   сервер тал, http://localhost:8080
              │  JDBC, Flyway
              ▼
          PostgreSQL 18 (reviewdb)                               localhost:5433
```

## Анх ажиллуулах (Windows)

Шаардлагатай: Node.js 22+, Java 25 (Temurin). PowerShell скрипт хориглосон бол `npm`-ийн оронд `npm.cmd` гэж бичнэ.

**1-р терминал: өгөгдлийн сан** (төслийн хавтас доторх PostgreSQL, суулгах шаардлагагүй). Нээлттэй үлдээнэ.

```powershell
cd C:\Users\Hongor\final-project\web
npm.cmd install
npm.cmd run db
```

**2-р терминал: сервер тал (REST API).** Анх асахдаа Flyway хүснэгтүүдийг үүсгэж, шалгуурын жинг (V2) оруулаад, хоосон өгөгдлийн санд туршилтын 12 байгууллага нэмнэ.

```powershell
cd C:\Users\Hongor\final-project\api
.\mvnw.cmd spring-boot:run
```

Swagger баримт: http://localhost:8080/swagger-ui.html

**3-р терминал: клиент тал.**

```powershell
cd C:\Users\Hongor\final-project\web
copy .env.example .env
npm.cmd run dev
```

Хөтчөөр http://localhost:3000 хаягаар орно.

## Нэвтрэх (хөгжүүлэлтийн горим)

`SMS_PROVIDER=mock` (анхдагч) үед SMS илгээхгүй: код нь API-ийн лог болон нэвтрэх хуудсанд шар хайрцагт харагдана.

- **Админ:** `99112233` (`ADMIN_PHONES`). `/admin` хуудас.
- **Энгийн хэрэглэгч:** өөр дурын 8 оронтой дугаар (6, 7, 8, 9-өөр эхэлсэн).
- **Байгууллагын төлөөлөгч:** хэрэглэгчээр нэвтэрч, `/business/register`-ээр хүсэлт гаргаад, админаар зөвшөөрүүлнэ.

Нууц түлхүүр, SMS, файлын сангийн тохиргоо `api/src/main/resources/application.properties`-д (орчны хувьсагчаар солино).

## Тест

```powershell
cd C:\Users\Hongor\final-project\api
.\mvnw.cmd test
```

40 тест: оноо тооцох алгоритмын 17, агуулгын шүүлтүүрийн 6, нэрээ нууцлалын 5 нэгжийн тест ба
REST API-г бодит PostgreSQL-тэй ажиллуулдаг 12 функцийн тест (`npm run db` ажиллаж байх шаардлагатай; эс бөгөөс алгасна).

## Гол шийдлүүд хаана байгаа вэ

| Файл | Агуулга |
|---|---|
| `api/src/main/resources/db/migration/` | Flyway: 10 хүснэгт (V1), шалгуур ба AHP жин (V2) |
| `api/.../scoring/` | AHP, Байесын дундаж, тогтмол жишиг цэгтэй TOPSIS |
| `api/.../service/ScoreService.java` | Байгууллагын оноог өгөгдлийн сангаас тооцож хадгалах |
| `api/.../service/CryptoService.java` | Утасны HMAC хэш, `author_key = HMAC(user_id, company_id)`, нэг удаагийн кодын токен |
| `api/.../service/ContentFilter.java` | Утас, и-мэйл, регистр, хориотой үг илрүүлэх |
| `api/.../config/SecurityConfig.java` | JWT (HS256) нэвтрэлт, CORS |
| `api/.../web/` | REST controller-ууд |
| `web/src/lib/api.ts` | Клиент талаас REST API дуудах, JWT-г httpOnly күүкид хадгалах |
| `web/src/app/` | Хуудсууд ба server action-ууд |
