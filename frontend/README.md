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

The initial milestone includes the immersive login, authentication API client, protected application shell and API-backed dashboard summary/alerts. Operational navigation routes are placeholders and must be implemented against the corresponding backend controllers and DTOs.
