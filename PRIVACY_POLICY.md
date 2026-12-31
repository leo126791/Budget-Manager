# Budget Manager 記帳管家 - 隱私權政策 (Privacy Policy)

**生效與最後更新日期：2026 年 11 月 26 日**

歡迎使用 **Budget Manager 記帳管家**（以下簡稱「本應用程式」或「我們」）。我們非常重視您的個人隱私與資料安全。本隱私權政策旨在詳細說明本應用程式如何處理、儲存、維護與保護您的資訊，以及您對自身資料所擁有的控制權利。

---

### 一、 資料收集與使用聲明 (Data Collection & Usage)

Budget Manager 是一款**以個人隱私保護為核心設計的 100% 本地離線運作記帳與預算管理工具**。
* **無外部伺服器收集**：我們未設置任何外部收集伺服器，不會上傳、收集、監控或分享您的任何個人財務資料、記帳細項、備註、類別設定或預算目標。
* **無第三方追蹤或廣告**：本應用程式**未使用**任何第三方廣告 SDK（如 AdMob）、數據分析 SDK（如 Firebase Analytics、Adjust）或廣告主識別碼 (Advertising ID/GAID)，亦未申請網際網路 (`INTERNET`) 或定位 (`LOCATION`) 權限。

---

### 二、 系統權限與醒目揭露說明 (System Permissions & Prominent Disclosure)

為了提供特定輔助功能，本應用程式僅會在您主動開啟相關功能並同意授權時，使用以下系統權限：
1. **通知存取權限 (`BIND_NOTIFICATION_LISTENER_SERVICE`)**：
   * **醒目揭露與同意機制**：僅當您主動開啟「Google Pay / LINE Pay 自動記帳」功能時，應用程式會先顯示醒目權限聲明對話框，經您明確點擊同意後才會引導至系統設定開啟。
   * **用途與讀取範圍**：僅由手機裝置本機端辨識傳入之 Google Pay / Google Wallet 與 LINE Pay 支付扣款通知中的交易金額與店家名稱，自動記錄至您的本地帳本，並主動過濾電子郵件與一般私人訊息。
   * **處理方式**：所有通知內容之讀取與解析均 **100% 於您的手機本機端離線進行**，絕不備份、上傳或分享至任何外部伺服器或第三方。
2. **推播通知與開機重設提醒 (`POST_NOTIFICATIONS` / `RECEIVE_BOOT_COMPLETED`)**：
   * **用途**：僅用於您主動啟用「定時記帳提醒」時，在您指定的時段發送本機記帳提醒通知，並在手機重開機後恢復提醒排程。
3. **系統文件選擇器 / 檔案分享 (`FileProvider` / Storage Access Framework)**：
   * **用途**：僅用於您主動點擊「匯出 CSV 財務報表」或選取備份檔案進行資料還原，無需存取整個裝置儲存空間。

---

### 三、 資料安全性與保護措施 (Data Security)

我們採用業界標準的技術防護措施保障您的本地資料安全：
* **本地資料庫沙盒隔離**：所有財務紀錄均儲存於 Android 系統沙盒隔離之 SQLite (Room) 本地資料庫中，其他應用程式無法存取。
* **原子寫入防毀損機制**：本機自動備份採用原子寫入 (Atomic Write) 技術與雙快照保護，確保裝置突發關機或斷電時資料完整不毀損。
* **個人雲端備份隱私**：若您主動透過系統分享面板將備份檔儲存至個人的 Google Drive，檔案僅存放於您個人的雲端硬碟空間，開發者與任何第三方均無權存取。

---

### 四、 資料保留與刪除政策 (Data Retention & Deletion)

* **資料保留**：您的記帳資料僅保存在您個人的手機裝置中，直到您主動刪除。
* **完整刪除方式**：由於本應用程式無註冊帳號機制且無伺服器端資料副本，您隨時可以透過以下方式 100% 完全且永久刪除所有資料：
  1. 在應用程式內刪除特定記帳條目、固定收支或存錢目標。
  2. 進入手機系統設定 ➔ 應用程式 ➔ Budget Manager ➔ 點擊「清除儲存空間 / 清除資料 (Clear Storage / Clear Data)」。
  3. 將本應用程式從手機中「解除安裝 (Uninstall)」。

---

### 五、 使用者權利與控制權 (User Rights & Control)

根據適用之個人資料保護法規（包括台灣《個人資料保護法》、歐盟 GDPR 及美國 CCPA），您對自身資料享有完全控制權：
* **查閱與更正權**：您可隨時在 App 內檢視、搜尋、修改或刪除任何財務紀錄與預算目標。
* **資料可攜權 / 匯出**：您可隨時免費將所有財務紀錄匯出為標準 CSV 報表或 JSON 完整備份檔。

---

### 六、 兒童隱私保護 (Children's Privacy)

本應用程式符合美國《兒童線上隱私保護法》(COPPA) 及 Google Play 家庭與兒童政策規範。我們不會收集任何個人可識別資訊，亦不含任何不當內容或誘導性消費。

---

### 七、 聯絡我們 (Contact Us)

若您對本隱私權政策或資料安全有任何疑問，歡迎透過電子郵件與我們聯繫：
* **電子郵件**：`support@budgetmanager.app`
* **開發團隊**：Budget Manager Dev Team

---

*(English Version)*

# Privacy Policy for Budget Manager

**Effective and Last Updated: November 26, 2026**

Welcome to **Budget Manager** ("we", "our", or "us"). We are committed to protecting your personal privacy and data security.

### 1. Zero Server Collection & 100% Local Storage
Budget Manager is an offline-first budget and expense tracking app. We do not request `INTERNET` or `LOCATION` permissions, and we do not collect, upload, store, or share any of your personal financial records, notes, categories, or budget targets on external servers. No third-party advertising SDKs or analytics trackers are included.

### 2. System Permissions & Prominent Disclosure
- **Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`)**: Requested only after you explicitly review and accept our in-app Prominent Disclosure dialog when enabling the optional "Google Pay / LINE Pay Auto-Capture" feature. Used strictly on-device to parse payment amounts and merchant names from Google Pay / Wallet and LINE Pay notifications while ignoring emails and personal messages. Notification content is processed 100% locally on your device and is never transmitted externally.
- **Notifications & Boot Completed (`POST_NOTIFICATIONS` / `RECEIVE_BOOT_COMPLETED`)**: Used solely to deliver user-configured daily expense reminders and restore reminder schedules after a device reboot.
- **System File Picker / FileProvider**: Used solely when you manually export CSV reports or select/share JSON backup files.

### 3. Data Retention & Deletion
All data stays in your device's sandboxed SQLite (Room) database. No user account is created and no server-side copies exist. You can permanently delete individual records inside the app, or erase all data immediately by clearing app storage in Android Settings or uninstalling the app.

### 4. Contact Us
For any privacy questions or inquiries, please contact us at: `support@budgetmanager.app`
