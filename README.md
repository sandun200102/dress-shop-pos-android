# Aurevix Fashion POS standalone V3
Offline Flutter / SQLite source. No PC or server at runtime. Run `python build.py` or use GitHub Actions workflow with repository secret POS_DEVELOPER_PASSWORD (12+ characters). The workflow generates the Android project and builds an APK. No APK or successful Flutter compilation is claimed.

V3 extends V2 with classic Bluetooth, raw TCP LAN and USB printer-class bulk ESC/POS output, receipt shop contact fields, developer-verified light/dark accent settings, and monthly/daily salary calculations using attendance overtime and advance deductions. USB requires OTG and Android permission; LAN requires local network. Scanner support is paired classic SPP with reconnect and Android-managed HID plus phone camera. V2 local modules, returns, permissions and backup are retained. Original desktop source remains in reference/original-pos.zip.

Known limitations: Flutter UI approximates original theme, not exact original React design. Receipt width setting is stored but exact 58/80mm layout and logo rasterization are not implemented. Exchanges remain separate return and sale operations, no atomic exchange. No WhatsApp report sharing, split payments, product images or full original feature parity. Backup is unencrypted. USB vendor-specific devices and BLE scanners are unsupported. No device or compilation tests performed; Python scripts syntax checked only. Do not use as production POS until validated.

## V4 additions
- Split cash/card/bank payments validated against total and stored with sales.
- Local product photo (tap inventory thumbnail) and shop logo (Shop Settings).
- ESC/POS raster logo, bold shop name and 32/48-column receipt, reprint from Sales.
- Invoice and salary report text-file sharing via Android share sheet (WhatsApp if installed).
- Cash-only exchange records return and replacement in one SQLite transaction; accounting records gross replacement and separate refund, not a dedicated linked exchange receipt.
- Existing database columns migrated without deleting existing records.

V4 is not compiled in this environment. Original React layout is not fully reproduced; report sharing is text rather than styled PDF/image, and report header/footer color settings are not implemented. Printer raster and paper-width behavior depend on hardware. Existing V3 limitations remain unless explicitly addressed above. Back up V3 before installing.

## V5 additions (source update, not compiled here)
- A5 PDF invoice, salary and GRN reports with logo and developer-selected header/footer colors. Android share sheet allows WhatsApp if installed. PDF uses built-in fonts, so non-Latin text needs additional font support.
- Light/dark gradient endpoint palettes, wider checkout two-column layout (760 logical pixels), original purple CSS palette reference retained.
- Per-module printer addresses, paper width and feed lines; barcode height in dots. Addresses entered manually; global device picker remains. Label width is not independently adjustable in millimeters.
- Exchange confirmation includes immediate PDF/thermal receipt option; exchange-specific receipt is not separately persisted for reprinting.
- Automatic rotating private JSON snapshots every 15 minutes while owner signed in (not background scheduling); manual export/restore still available. Private snapshots cannot yet be selected directly in restore UI. Keep external backups.
- Original React UI is not fully reproduced; image-format sharing is not included. Hardware and V5 build have not been tested. V4 source is retained as the baseline.

## V6 (1.6.0+6)
- Tablet sidebar using original React purple palette; phone drawer and responsive checkout retained. Not a pixel-identical port.
- Searchable checkout catalog, batches of 40 visible products, incremental stock refresh following successful checkout.
- Select paired Bluetooth/USB device per printer module or manually enter LAN address. Bluetooth printers reconnect on each print job, not a continuous connection. Pair in Android Settings first; refresh after permission grant. Device list includes paired devices, not a hardware-filtered discovery list.
- Checkout profile test receipt and drawer-only ESC/POS pulse.
- Label width/height/margin/default copies; ESC/POS dot/feed approximation at 203 dpi, not gap-sensor calibration.
- PDF or paginated PNG report sharing through Android share sheet; PNG uses text and configured report colors.
- Automatic backup history and confirmed transactional restore; unchanged foreground-only backup cadence.
- Same database and package ID; back up before installing. Existing APK signing key must match for in-place update.
- Flutter build and hardware behavior not verified in this environment. GitHub workflow retained.

## V7 React-inspired visual update
Uses original CSS light/dark surface, border and text colors, 216px sidebar, active navigation stripe, module icons, responsive catalog tiles, current-sale panel, metric cards and split authentication shell. V6 database and native integrations unchanged. Not a pixel-identical port: native Flutter typography and module-specific forms differ, and the original React charts and other interface components are not fully reproduced. No Flutter compilation or visual comparison performed in this environment.

## V8 responsive UI update
- Width-based navigation: persistent sidebar at >=1000 logical pixels with sufficient height; drawer otherwise.
- Checkout uses side-by-side catalog/cart when content width is >=760; compact layout has a persistent cart jump button and back-to-products link.
- Adaptive product and dashboard grids; larger card heights for increased text scale; compact action cards for inventory, sales and returns.
- Scrollable forms/content, keyboard dismissal on drag, per-page scroll storage, content max width on large tablets.
- No database schema or native Bluetooth/printing changes in V8. Version 1.8.0+8.
- Build via existing GitHub workflow. Compilation and device layout testing have not been performed here.
- Suggested checks: 320/360/390 logical pixel phones, 600/800/1024 tablet portrait/landscape, keyboard open, large text, light/dark theme, checkout with many items and long names.

## Java 21 build fix
GitHub Actions uses Temurin JDK 21 and pins Flutter 3.50.1 (the version in the reported build log). Flutter is explicitly configured to use JAVA_HOME. Lint remains enabled. Local builds should use JDK 21 and `flutter config --jdk-dir="<JDK 21 path>"`. APK build not verified here.
