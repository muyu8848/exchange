<div align="center">

**An All-in-One Multi-Asset Trading Platform Built with Spring Boot + Vue 3**

[简体中文](README.md) | [English](README_EN.md)

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.4.5-brightgreen)
![Java](https://img.shields.io/badge/Java-8-orange)
![Vue](https://img.shields.io/badge/Vue-3.x-brightgreen)
![uni-app](https://img.shields.io/badge/uni--app-3.x-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![Redis](https://img.shields.io/badge/Redis-6%2B-red)

</div>

## Overview

`exchange` is a **complete centralized multi-asset trading system**, covering the user client (uni-app multi-platform H5 / Mini Programs / App), the PC web terminal (Vue 3 + Vite trading desktop), the operations admin panel (Vue 3 + Vite), and backend services (Spring Boot). It supports more than ten business domains including spot trading, C2C, flash contracts, perpetual contracts, wealth management, deposits & withdrawals, instant swap, referral rebates, membership & security, and platform operations. Its perpetual contracts cover crypto, US stocks, precious metals and commodities, with a dedicated TradFi market category, asset-category filtering and 24/7 trading, together with full capabilities in order matching, interest accrual, risk control, and backend operations.

This repository presents part of the codebase. For the complete source code, deployment solutions, or custom development, please contact us via the section below.

## Live Demo

> The demo environment is for feature exploration only. Data may be reset periodically. Do not use it for real asset operations.

| Platform | URL | Account | Password |
|---|---|---|---|
| User H5 | [http://45.133.239.220:8082/#/subPages/auth/login](http://45.133.239.220:8082/#/subPages/auth/login) | 13100000000 | 123456 |
| PC Web | [http://45.133.239.220:8084/login](http://45.133.239.220:8084/login) | 13100000000 | 123456 |
| Admin Panel | [http://45.133.239.220:8083/login](http://45.133.239.220:8083/login) | admin | 123 |
| Android App | [http://45.133.239.220:8082/android.apk](http://45.133.239.220:8082/android.apk) | 13100000000 | 123456 |

## Features

- **Multi-Platform Coverage**: uni-app user client (H5 / Mini Programs / App) + PC web trading terminal + Vue 3 operations admin panel.
- **PC Trading Terminal**: desktop-grade layout with spot / perpetual contract (crypto and TradFi) order entry, K-line plus order book depth, assets & statements, and unified entries for C2C and wealth management.
- **Spot Trading**: limit / market orders, plan orders, order book depth, and interactive K-line charts.
- **C2C Trading**: trading hall, posting ads, buy/sell orders, appeals & chat, and merchant management.
- **Flash Contracts**: opening/closing by term, odds configuration, automatic settlement and compensation tasks.
- **Perpetual Contracts**: crypto and TradFi multi-asset perpetual contracts with isolated margin, funding rates, liquidation checks, and plan order matching.
- **TradFi Multi-Asset Perpetuals**: USDT-margined perpetual contracts for US stocks (AAPL, TSLA, NVDA, MSFT, AMZN, META, GOOGL, COIN, MSTR), precious metals (XAU, XAG, XPT, XPD), and commodities (CL, BZ, NG, XCU), with asset-category filtering, a dedicated TradFi market board, 24/7 trading, and admin symbol configuration.
- **Wealth Management**: flexible / fixed-term products, subscriptions & redemptions, interest accrual and details.
- **Asset Management**: deposits / withdrawals, internal transfers, transaction history, and USDT valuation.
- **Instant Swap**: fast exchange between assets with order records.
- **Referral Rebates**: multi-level teams, rebate records and configuration.
- **Membership & Security**: registration & login, identity verification, Google Authenticator, fund password, login devices & security settings, and internal notifications.
- **Admin Panel**: 70+ management pages covering users, orders, assets, risk control, symbol & parameter configuration and dashboards, including asset category, trading session, leverage, funding rate and precision settings.
- **Internationalization**: Simplified Chinese / Traditional Chinese / English.

## Tech Stack

| Layer | Technology | Description |
|---|---|---|
| Client | uni-app, Vue 3, Vite, Wot UI, UnoCSS, Pinia, Alova, vue-i18n, klinecharts | H5 / Mini Programs / App |
| PC Web | Vue 3, TypeScript, Vite, TDesign Vue Next, Pinia, Axios, vue-router, ECharts, klinecharts | Desktop trading terminal |
| Admin | Vue 3, TypeScript, Vite, TDesign Vue Next, Pinia, Axios, ECharts | Operations admin panel |
| Backend Framework | Spring Boot 2.4.5, Java 8, Spring Data JPA, Hibernate | Layered monolithic architecture |
| Security & Concurrency | Sa-Token, Redis, Redisson (distributed lock `@Lock`, Topic messaging) | Authentication / sessions / concurrency control |
| Data Storage | MySQL, Redis | Business data + cache |
| Scheduled Tasks | Spring `@Scheduled` (12-thread pool) | 22 background jobs: matching, liquidation, interest accrual, market data sync, data conversion and cleanup |
| Market Data | OkHttp REST + WebSocket (subscribing to public OKX channels) | K-line and order book synchronization for crypto and TradFi symbols (TradFi uses corresponding `*-USDT-SWAP` perpetual market data) |
| Utilities | Hutool, EasyExcel, Lombok, javax.mail | Common utilities |
| Build & Deployment | Maven, Vite, Nginx | Separated frontend and backend deployment |

## Supported Markets

| Asset Class | Example Symbols | Trading Mechanism |
|---|---|---|
| Crypto | BTC-USDT, ETH-USDT | USDT-margined perpetual, 24/7 |
| US Stocks | AAPL-USDT, TSLA-USDT, NVDA-USDT | USDT-margined perpetual, 24/7 |
| Precious Metals | XAU-USDT, XAG-USDT, XPT-USDT, XPD-USDT | USDT-margined perpetual, 24/7 |
| Commodities | CL-USDT, BZ-USDT, NG-USDT, XCU-USDT | USDT-margined perpetual, 24/7 |

> The stock, precious metals and commodity symbols above are all USDT-margined perpetual contract products. Their prices and K-lines track the corresponding OKX perpetual markets and do not involve actual securities, futures, or physical delivery.

## Screenshots

### User Client

<table>
  <tr>
    <td align="center"><img src="screenshot/1.jpg" width="180" alt="Home"></td>
    <td align="center"><img src="screenshot/2.jpg" width="180" alt="Spot Trading"></td>
    <td align="center"><img src="screenshot/3.jpg" width="180" alt="Perpetual Contracts"></td>
    <td align="center"><img src="screenshot/4.jpg" width="180" alt="K-line Chart"></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshot/5.jpg" width="180" alt="Assets"></td>
    <td align="center"><img src="screenshot/6.jpg" width="180" alt="Wealth Management"></td>
    <td align="center"><img src="screenshot/7.jpg" width="180" alt="C2C Trading Hall"></td>
    <td align="center"><img src="screenshot/8.jpg" width="180" alt="My C2C Ads"></td>
  </tr>
</table>

### PC Web

<table>
  <tr>
    <td align="center"><img src="screenshot/pc/1.png" width="460" alt="PC Home"></td>
    <td align="center"><img src="screenshot/pc/2.png" width="460" alt="PC Spot Trading"></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshot/pc/3.png" width="460" alt="PC Perpetual Contracts"></td>
    <td align="center"><img src="screenshot/pc/4.png" width="460" alt="PC Assets"></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshot/pc/5.png" width="460" alt="PC Wealth Overview"></td>
    <td align="center"><img src="screenshot/pc/6.png" width="460" alt="PC C2C Trading Hall"></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshot/pc/7.png" width="460" alt="PC My Ads"></td>
    <td align="center"><img src="screenshot/pc/8.png" width="460" alt="PC Statements"></td>
  </tr>
</table>

## Contact Us

For complete source code, deployment solutions, or custom development, please contact us via:

Telegram: [muyu8848](https://t.me/muyu8848)

## License

The open-source portion of this project is licensed under the [MIT License](LICENSE). Licensing and use of the complete production-grade source code are subject to separate agreements.

---

> ⚠️ **Disclaimer**
>
> This project is provided for **learning, research and technical exchange only**, and does not constitute any investment advice or commitment of financial services.
>
> - This project is not intended for, and does not support, unauthorized real financial business operations. Do not use it to hold real funds.
> - Digital assets and leveraged / contract trading involve high risks. Any deployment, operation, promotion and the associated compliance responsibilities are solely borne by the user.
> - This project is provided "as is", without any express or implied warranties of availability, stability, security or returns.
> - If user data is collected or processed, the user is responsible for complying with applicable local laws and privacy regulations.
> - This project implements an interaction style inspired by mainstream exchanges and has no affiliation, cooperation or authorization from any official exchange.
> - The stock, precious metals and commodity symbols on the platform are all perpetual contract products. They do not constitute actual securities, commodity or futures trading and do not involve physical delivery; related displays are for technical demonstration only.
