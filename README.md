# AFRINA AI MUSE — Executive AI Companion & Haute Couture Studio

AFRINA AI MUSE is a native Android application built with Kotlin and Jetpack Compose featuring two permanent AI intelligences (**Darya / دریا** and **Sara / سارا**), isolated three-tier character memories, Room-backed salon CRM & financial ledger, virtual bridal & beauty try-on, and hardware-backed credential security.

---

## 🌟 Key Features

1. **Dual Permanent AI Intelligences**:
   - **Eastern Muse — Darya (دریا)**: Creative Director specializing in Haute Couture fashion, Gulf aesthetics, bridal styling, beauty atelier diagnostics, content marketing, and storytelling.
   - **Western Muse — Sara (سارا)**: Technology Director specializing in software engineering, Android Clean Architecture, Kotlin/Compose, GitHub workflow automation, and executive operations.
2. **Full-Body 2.5D Avatar & Self-Modeling Studio**:
   - Interactive Canvas rendering of character silhouettes, curated wardrobe categories, hair/wig/lens styling, and 10 virtual environments.
   - Offline privacy tools for self-modeling: **Face Pixelation**, **Blur**, **Rose & Venetian Masks**, proportional body shaping, and skin tone adjustments.
3. **Salon CRM ("مشتری‌برگردان") & Financial Ledger**:
   - Track client retention cycles, referrer attribution (`معرف`), satisfaction scores (1–5 stars), return probability, stylist commissions, material costs, and debtor/creditor balances.
   - Built-in **Salon ROI Calculator** with 21% launch discount modeling and Tether (USDT) equivalents.
4. **Hardened Privacy, Migrations & Security**:
   - Hardware-backed **Android Keystore (`AES/GCM/NoPadding`)** encryption for GitHub, Telegram, and Instagram connector tokens (`SecureTokenStore`).
   - Explicit non-destructive Room migrations (`v1` → `v8`, `exportSchema = true`) preserving all salon records across updates.
   - Cloud backup disabled (`allowBackup="false"`) with explicit `backup_rules.xml` and `data_extraction_rules.xml` exclusions, plus an in-app **Privacy & Data Safety Consent Dialog**.
5. **Cloud AI & Honest Offline Rule-Based Resilience**:
   - Cloud calls use Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` and automatic `gemini-3.5-flash-lite` failover) with native `systemInstruction` isolation and variant-specific App Check (`debugImplementation` vs release reCAPTCHA).
   - When offline or rate-limited, falls back seamlessly to a deterministic offline rule-based assistant (`LocalFallbackProvider`).

---

## 📱 Hardware & Compatibility

- **Target OS**: Android 7.0+ (API 24 to 36)
- **Reference Device**: Xiaomi Redmi Note 8 (Snapdragon 665, 4 GB RAM)
- **Palette**: Deep Black (`#0B0B0E`), Champagne Gold (`#D4AF37`), Warm Ivory (`#FDFBF7`)
