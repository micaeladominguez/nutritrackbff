# NutriTrack BFF — Spring Boot Backend

API REST para NutriTrack. Maneja auth con JWT propio y conecta directo a la DB de Supabase vía JDBC.

## Stack
- **Kotlin** + **Spring Boot 3.3**
- **Spring Security** + **JWT** (jjwt)
- **Spring Data JPA** + **PostgreSQL** (Supabase DB)
- **Gradle** (Kotlin DSL)

## Setup

### 1. Variables de entorno

Creá un archivo `.env` en la raíz (o configurá en IntelliJ → Run → Edit Configurations → Environment Variables):

```
SUPABASE_DB_URL=jdbc:postgresql://db.TU_PROJECT_ID.supabase.co:5432/postgres
SUPABASE_DB_USER=postgres
SUPABASE_DB_PASSWORD=TU_DB_PASSWORD
JWT_SECRET=una-clave-secreta-larga-de-al-menos-32-caracteres-aqui
CORS_ORIGINS=http://localhost:3000
```

**Dónde encontrar cada valor en Supabase:**
- `SUPABASE_DB_URL`: Project Settings → Database → Connection string → JDBC → reemplazá `[YOUR-PASSWORD]`
- `SUPABASE_DB_PASSWORD`: Project Settings → Database → Database password
- `JWT_SECRET`: cualquier string largo y random (ej: `openssl rand -base64 32` en terminal)

### 2. Correr el SQL de migración

En Supabase SQL Editor, corré el contenido de:
```
src/main/resources/migration-add-app-users.sql
```

### 3. Correr el proyecto

```bash
# En IntelliJ: botón Run en NutritrackBffApplication.kt
# O desde terminal:
./gradlew bootRun
```

El servidor arranca en `http://localhost:8080`

## Endpoints

### Auth (público)
```
POST /api/auth/register   { name, email, password }  → { token, user }
POST /api/auth/login      { email, password }         → { token, user }
GET  /api/auth/me                                     → { id, name, email }
```

### Todos los demás requieren header:
```
Authorization: Bearer <token>
```

### Foods
```
GET    /api/foods
POST   /api/foods         { name, kcal, protein, carbs, fats, fiber?, brand?, unit? }
PUT    /api/foods/:id
DELETE /api/foods/:id
```

### Recipes
```
GET    /api/recipes
POST   /api/recipes       { name, finalWeight, notes?, ingredients: [{foodItemId, grams}] }
PUT    /api/recipes/:id
DELETE /api/recipes/:id
```

### Daily Log
```
GET    /api/log                    → log de hoy
GET    /api/log/2025-01-15         → log de una fecha
PATCH  /api/log/2025-01-15         { dayKind?, waterMl?, hunger?, energy?, digestion? }
POST   /api/log/meals              { mealType, foodItemId?, recipeId?, grams, date? }
DELETE /api/log/meals/:id
```

### Measurements
```
GET  /api/measurements
POST /api/measurements     { date?, weight?, waist?, hips?, thigh?, arm?, underbust? }
```

### Goals
```
GET /api/goals
PUT /api/goals   { kcal, protein, carbs, fats, water, fiber }
```

### Week
```
GET /api/week              → semana actual
GET /api/week?monday=2025-01-13
```

## Conectar el front (Next.js)

Reemplazá `lib/db.ts` en el front para que llame a esta API en vez de Supabase directamente.
Guardá el token en `localStorage` o una cookie al hacer login/register.

## Deploy

Railway o Render tienen plan gratuito para Spring Boot:
1. Push a GitHub
2. Conectar repo en Railway → New Project → Deploy from GitHub
3. Agregar las variables de entorno en Railway
4. El puerto lo detecta automático (`PORT` env var)
