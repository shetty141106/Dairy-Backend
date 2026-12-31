# DairyOS Frontend

Immersive dark-mode admin web application for the Dairy Management System.

## Requirements

- Node.js 20+
- npm 10+

## Setup

```bash
cd frontend
npm install
cp .env.example .env
npm run dev
```

The Vite development server runs at http://localhost:5173. The backend is expected at http://localhost:8081 by default.

Set `VITE_API_BASE_URL` in `.env` when the backend runs elsewhere. Configure backend CORS to allow the frontend origin.

## Scripts

- `npm run dev` — local development
- `npm run build` — TypeScript project build and production bundle
- `npm run preview` — preview the production bundle
- `npm run lint` — ESLint

## Current scope

The current admin web foundation includes the immersive login, authentication API client, protected application shell, API-backed dashboard, Orders and Subscriptions workflows, and reusable live-data management screens for the configured admin modules. Several complex module mutations still need dedicated forms and verification; see the three project tracking documents in ../docs. Frontend CI runs ESLint and a TypeScript/Vite production build. Live backend authorization, CORS and end-to-end workflows must still be verified locally.
