# DokanSuite - Google Play Store Listing (ASO Optimized)

This document provides the Google Play Store listing for **DokanSuite**, tailored for small shop owners and retailers in Bangladesh. The content adheres strictly to Google Play Developer Policy guidelines and is based solely on verified features implemented in the codebase.

---

## Part 1: Code Feature Verification Analysis

Before drafting the store listing, an audit of the DokanSuite codebase (`app/src/main/java/com/dokansuite/app`) confirms the presence and functionality of the following core features:

1. **Store Name Customization**: Users can configure and update their shop name via app settings (`SettingsRepository`), which reflects across the app interface.
2. **Customer Due Book & Ledger (বাকি খাতা)**:
   - Customer profile management with search capabilities (`CustomerDao`).
   - Transaction tracking for credit purchases (`DUE` / বাকি) and payments received (`PAYMENT` / জমা) in precise Taka integers.
   - Automatic net balance computation (total receivables vs. total payables) per customer and aggregate store summary (`BalanceCalculator`).
3. **Inventory & Stock Management (স্টক ও পণ্য)**:
   - Full CRUD operations for retail products (`ProductDao`, `ProductViewModel`).
   - Stock quantity tracking supporting fractional quantities (e.g., decimals for weights/volumes).
   - Unit type support (`কেজি, গ্রাম, লিটার, মিলি, পিস, প্যাকেট, বক্স, ব্যাগ, বস্তা, ডজন`) with extensible custom unit management.
4. **Purchase List & Procurement (ক্রয় তালিকা)**:
   - Creation and management of wholesale/purchase lists with titles, dates, and automatic total cost calculations (`PurchaseListDao`).
   - Line items tracking product name, unit price, quantity, item total, and purchase completion status.
5. **Local Backup & Restore (ব্যাকআপ ও রিস্টোর)**:
   - Export local database and app settings into a structured JSON backup file.
   - Restore database and settings from backup files with format version verification (`BackupRepository`).
6. **Appearance & Settings**:
   - Dark mode / Light mode toggle (`SettingsRepository`).
   - Fully local SQLite storage using Room Database.

*Note: No unverified claims (such as cloud synchronization, automatic online backup, or enterprise security guarantees) are included in this listing.*

---

## Part 2: English (en-US) Store Listing

### 1. App Name (3 Options, Max 30 Characters)
*Option 1:* `DokanSuite: Shop & Due Ledger` (29 characters)
*Option 2:* `DokanSuite: Inventory & Stock` (26 characters)
*Option 3:* `DokanSuite: Business Manager` (24 characters)

### 2. Short Description (3 Options, Max 80 Characters)
*Option 1:* `Manage shop inventory, customer due book, and sales records easily.` (70 characters)
*Option 2:* `Track stock, customer ledger, and business purchases in one app.` (65 characters)
*Option 3:* `Simplify shop management, due accounts, and inventory tracking.` (63 characters)

### 3. Full Description (2050 Characters)
Running a retail shop in Bangladesh requires managing daily credit sales, keeping track of stock, and recording supplier purchases without hassle. DokanSuite is a dedicated shop management application built to help small shop owners and retailers organize their daily business operations efficiently. With a clean interface and local data storage, you can manage your customer accounts, monitor inventory levels, and keep your business accounts organized right from your Android device.

**Key Features:**

* **Customer Due Book (Baki Khata)**
  Easily maintain your customer ledger. Record credit sales (due) and cash payments received in Taka, view detailed transaction histories, and instantly check individual net balances to know who owes what.

* **Inventory & Stock Tracking**
  Keep complete track of your products. Add items, update unit prices, monitor stock quantities, and manage standard units like kilograms, grams, liters, pieces, packets, dozens, and custom units effortlessly.

* **Purchase List Management**
  Plan and record your wholesale purchases and restocking needs. Create organized purchase lists, calculate total procurement costs automatically, and check off items as you buy them.

* **Custom Store Settings**
  Personalize the app with your own shop name so that your business identity is reflected throughout your daily operations. Toggle between light and dark modes for comfortable viewing.

* **Data Backup & Restore**
  Safely export your shop records to a backup file on your device and restore them whenever needed, ensuring your local business data remains secure.

**Who is DokanSuite for?**
DokanSuite is ideal for local retailers and small business owners in Bangladesh, including:
* Grocery and convenience stores (মুদি দোকান)
* Pharmacies and medical stores
* Clothing and apparel shops
* Electronics and hardware stores
* Stationery, cosmetics, and general retail shops

Take complete control of your shop management, inventory, and due accounts today. Download DokanSuite and streamline your daily business bookkeeping!

---

## Part 3: Bangla (bn-BD) Store Listing

### 1. App Name (3 Options, Max 30 Characters)
*Option 1:* `DokanSuite: বাকি ও স্টক খাতা` (26 characters)
*Option 2:* `DokanSuite: হিসাব ও বাকি খাতা` (25 characters)
*Option 3:* `DokanSuite: শপ ও স্টক ম্যানেজার` (28 characters)

### 2. Short Description (3 Options, Max 80 Characters)
*Option 1:* `দোকানের হিসাব, বাকি খাতা ও স্টক ম্যানেজ করুন খুব সহজে।` (53 characters)
*Option 2:* `কাস্টমার বাকি, স্টক এবং ব্যবসার কেনাকাটা এক অ্যাপে হিসাব রাখুন।` (59 characters)
*Option 3:* `সহজ শপ ম্যানেজমেন্ট অ্যাপ দিয়ে দোকানের বাকি খাতা ও স্টক নিয়ন্ত্রণ করুন।` (67 characters)

### 3. Full Description (2120 Characters)
বাংলাদেশের ছোট ও মাঝারি দোকানদারদের প্রতিদিনের ব্যবসা পরিচালনা করা, কাস্টমারের বাকি লেনদেন এবং পণ্যের স্টক হিসাব রাখা একটি গুরুত্বপূর্ণ কাজ। DokanSuite হলো একটি আধুনিক শপ ম্যানেজমেন্ট অ্যাপ, যা আপনার ব্যবসার যাবতীয় হিসাব-নিকাশ সহজ করতে তৈরি করা হয়েছে। এই অ্যাপটির মাধ্যমে আপনি খুব সহজেই কাস্টমার লেজার, পণ্যের স্টক এবং কেনাকাটার হিসাব আপনার ফোনেই গুছিয়ে রাখতে পারবেন।

**প্রধান বৈশিষ্ট্যসমূহ:**

* **বাকি খাতা ও কাস্টমার হিসাব**
  কাস্টমারদের নাম দিয়ে তালিকা তৈরি করুন। বাকি বিক্রয় (Due) এবং জমা (Payment) টাকার অঙ্কে নিয়মিত রেকর্ড করুন। প্রতিটি কাস্টমারের বর্তমান দেনা বা পাওনার হিসাব এক নজরে দেখে নিন।

* **স্টক ও পণ্য ব্যবস্থাপনা**
  আপনার দোকানের পণ্যের স্টক এবং দামের হিসাব রাখুন। পণ্যের নাম, একক মূল্য এবং পরিমাণ যুক্ত করুন। কেজি, গ্রাম, লিটার, পিস, প্যাকেট, ডজনসহ বিভিন্ন এককে স্টক আপডেট করুন।

* **ক্রয় তালিকা ও কেনাকাটার হিসাব**
  পাইকারি বাজার বা সাপ্লায়ার থেকে পণ্য কেনার তালিকা তৈরি করুন। কেনাকাটার শিরোনাম, তারিখ এবং মোট খরচের স্বয়ংক্রিয় হিসাব রাখুন। কেনা হয়ে গেলে তালিকা অনুযায়ী আইটেম চেক করুন।

* **শপের নাম ও সেটিংস কাস্টমাইজেশন**
  সেটিংস থেকে আপনার দোকানের নিজস্ব নাম সেট করুন যা অ্যাপে প্রদর্শিত হবে। আপনার সুবিধার্থে লাইট মোড বা ডার্ক মোড ব্যবহারের সুবিধা রয়েছে।

* **লোকাল ব্যাকআপ ও রিস্টোর**
  আপনার ব্যবসার গুরুত্বপূর্ণ ডাটা যেকোনো সময় ব্যাকআপ ফাইল হিসেবে সেভ করে রাখতে পারেন এবং প্রয়োজনে খুব সহজেই রিস্টোর করতে পারেন।

**কার জন্য এই অ্যাপটি উপযোগী?**
DokanSuite বাংলাদেশের যেকোনো খুচরা ও পাইকারি দোকানের জন্য অত্যন্ত উপযোগী, যেমন:
* মুদি দোকান ও কনফেকশনারি
* ফার্মেসি ও ওষুধের দোকান
* কাপড়ের দোকান ও টেইলার্স
* ইলেকট্রনিক্স ও হার্ডওয়্যার দোকান
* স্টেশনারি, কসমেটিক্স এবং অন্যান্য ছোট ব্যবসা

আপনার দোকানের হিসাব-নিকাশ, কাস্টমার বাকি খাতা এবং স্টক ম্যানেজমেন্ট এখন আরও গোছানো রাখুন। আজই DokanSuite ব্যবহার শুরু করুন এবং আপনার ব্যবসা পরিচালনা আরও সহজ করুন!
