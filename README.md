# Expense Tracker

A full-stack web app for tracking personal expenses. Users create an account, record their expenses
in their own categories, filter and sort the list, and see where their money goes on a dashboard with charts.

![Dashboard](docs/screenshots/dashboard.png)

## Features

- Registration and login with JWT; every user sees and changes only their own data
- Categories and expenses: add, edit, delete
- Expense list with filters (date range, category, amount), sorting and paging, all kept in the URL
- Dashboard: totals, spending per month and per category for a chosen period
- Validation on both sides and consistent error messages

![Expense list](docs/screenshots/expenses.png)

## Tech stack

- **Backend:** Java 17, Spring Boot 4 (Web MVC, Data JPA, Security), PostgreSQL, JUnit 5 and Mockito
- **Frontend:** React, Vite, React Router, axios, Recharts, CSS Modules
- **Tools:** Maven, Docker Compose

## Getting started

Requirements: Java 17, Node.js 20.19+ (or 22.12+), Docker.

1. Copy `.env.example` to `.env`, choose a database password and set `JWT_SECRET`
   (generate one with `openssl rand -base64 32`).
2. Start the database: `docker compose up -d db`
3. Start the backend: `cd backend && ./mvnw spring-boot:run` (runs on port 8080)
4. Start the frontend: `cd frontend && npm install && npm run dev`, then open http://localhost:5173

Backend tests run on an in-memory H2 database, so they need neither Docker nor `.env`: `cd backend && ./mvnw test`

## About this project

A portfolio project, built step by step with the help of an AI coding agent (Claude Code).
The instructions the agent followed are in [CLAUDE.md](CLAUDE.md), and the plan with the decisions made along the way
is in [docs/PLAN.md](docs/PLAN.md) (in Polish).
