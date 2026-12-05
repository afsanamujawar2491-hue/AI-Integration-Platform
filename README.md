# AI Integration Platform

React + Vite frontend and Spring Boot backend for choosing AI providers/models and chatting with OpenAI, NVIDIA Build, and OpenRouter.

This AI-only version does **not** use user registration, JWT authentication, MySQL, or a database. Provider API keys stay in the backend environment variables.

## 1. Deploy the backend to Render

Create a **Web Service** from this repository:

- Runtime: **Docker**
- Root Directory: `backend`
- Dockerfile: `Dockerfile`

Add these environment variables in Render (only add keys for providers you plan to use):

- `OPENAI_API_KEY`
- `NVIDIA_API_KEY`
- `OPENROUTER_API_KEY`
- `FRONTEND_URL` = your Vercel site URL, for example `https://your-app.vercel.app`

Render provides `PORT` automatically. No database or `JWT_SECRET` is needed for this AI-only backend.

After deployment, test `https://YOUR-RENDER-SERVICE.onrender.com/api/health`.

## 2. Deploy the frontend to Vercel

Import the same repository into Vercel and set:

- Root Directory: `frontend`
- Framework Preset: Vite
- Build Command: `npm run build`
- Output Directory: `dist`

Add this Vercel environment variable:

- `VITE_API_BASE_URL` = `https://YOUR-RENDER-SERVICE.onrender.com` (no trailing slash)

Deploy or redeploy after adding the variable.

## 3. Local development

Backend (from `backend`):

```powershell
.\mvnw.cmd spring-boot:run
```

Frontend (from `frontend`):

```powershell
npm install
npm run dev
```

The frontend's Vite proxy sends local `/api` requests to `http://localhost:8080`. Keep `VITE_API_BASE_URL` blank locally.

## Security notes

Never put provider API keys in frontend `.env` files or commit real keys to GitHub. If a real key was ever committed, revoke it and create a replacement. Configure all real keys only in Render's Environment settings.
