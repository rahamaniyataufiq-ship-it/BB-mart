package com.biggboss.mart;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.*;
import com.google.firebase.database.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    private static final String HELPLINE = "9278189704", WA_NUM = "919278189704", UPI_ID = "8858819704@nyes", PIN = "1234";
    private static final String FAST2SMS_KEY = "bzHOFWEBkwr7FNPeRCEw9qU7k8ob43E8JUDMijzIXsLP9PFARO4jCQ9dYllZWawMuuWu15qeaJSwcexJ";

    static class Product {
        public String id, name, category, desc, imageUrl, rating;
        public int price, mrp;
        public boolean isLive;
        public Product() {}
        public Product(String id, String name, String cat, int price, int mrp, String img, String desc, String rate, boolean live) {
            this.id = id; this.name = name; this.category = cat; this.price = price; this.mrp = mrp;
            this.imageUrl = img; this.desc = desc; this.rating = rate; this.isLive = live;
        }
    }

    private final List<Product> allProducts = new ArrayList<>();
    private final Map<String, Integer> cart = new LinkedHashMap<>();
    private final Map<String, Bitmap> imgCache = new HashMap<>();
    private String selCat = "All", query = "", verId = "";
    private LinearLayout productBox;
    private Button btnCart;
    private SharedPreferences prefs;
    private int taps = 0;
    private FirebaseAuth mAuth;
    private DatabaseReference dbProd, dbOrd;

    private static String img(String id) { return "https://images." + "unsplash.com" + "/photo-" + id + "?w=400"; }
    private GradientDrawable roundBg(String hex, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(Color.parseColor(hex)); g.setCornerRadius(r); return g; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#FFB300"));
        prefs = getSharedPreferences("BBMartCloud", MODE_PRIVATE);
        mAuth = FirebaseAuth.getInstance();
        dbProd = FirebaseDatabase.getInstance().getReference("bbmart_products");
        dbOrd = FirebaseDatabase.getInstance().getReference("bbmart_orders");
        if (!prefs.contains("phone")) showOtpLogin();
        else buildStore();
    }

    private void showOtpLogin() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.parseColor("#FFC107"));
        root.setGravity(Gravity.CENTER); root.setPadding(52, 52, 52, 52);

        TextView badge = new TextView(this);
        badge.setText("BB MART"); badge.setTextColor(Color.parseColor("#FFC107")); badge.setTextSize(30);
        badge.setTypeface(null, Typeface.BOLD); badge.setPadding(44, 22, 44, 22); badge.setBackground(roundBg("#1A1A1A", 28));

        TextView title = new TextView(this);
        title.setText("\nWelcome to BB MART\nSecure SMS OTP Login"); title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.parseColor("#1A1A1A")); title.setTextSize(19); title.setTypeface(null, Typeface.BOLD);

        EditText etName = new EditText(this); etName.setHint("Full Name"); etName.setBackground(roundBg("#FFFFFF", 16)); etName.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(-1, -2); lp1.setMargins(0, 28, 0, 18); etName.setLayoutParams(lp1);

        EditText etPhone = new EditText(this); etPhone.setHint("10-Digit Mobile Number"); etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setBackground(roundBg("#FFFFFF", 16)); etPhone.setPadding(28, 24, 28, 24);

        EditText etOtp = new EditText(this); etOtp.setHint("Enter 6-Digit SMS OTP"); etOtp.setInputType(InputType.TYPE_CLASS_NUMBER);
        etOtp.setBackground(roundBg("#FFFFFF", 16)); etOtp.setPadding(28, 24, 28, 24); etOtp.setVisibility(View.GONE);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, -2); lp2.setMargins(0, 18, 0, 0); etOtp.setLayoutParams(lp2);

        Button btn = new Button(this); btn.setText("Send SMS OTP ➔"); btn.setBackground(roundBg("#1A1A1A", 18));
        btn.setTextColor(Color.parseColor("#FFC107")); btn.setTextSize(16); btn.setTypeface(null, Typeface.BOLD); btn.setPadding(36, 26, 36, 26);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(-1, -2); lp3.setMargins(0, 28, 0, 0); btn.setLayoutParams(lp3);

        btn.setOnClickListener(v -> {
            String name = etName.getText().toString().trim(), phone = etPhone.getText().toString().trim();
            if (name.isEmpty() || phone.length() < 10) { Toast.makeText(this, "Enter valid Name & Mobile", Toast.LENGTH_SHORT).show(); return; }
            String cleanPhone = phone.replace("+91", "").replaceAll("[^0-9]", "");
            if (cleanPhone.length() > 10) cleanPhone = cleanPhone.substring(cleanPhone.length() - 10);

            if (etOtp.getVisibility() == View.GONE) {
                btn.setEnabled(false); btn.setText("Sending OTP...");
                verId = String.valueOf(100000 + new Random().nextInt(900000));
                final String targetPhone = cleanPhone;
                new Thread(() -> {
                    try {
                        String msg = URLEncoder.encode("Your BB MART login OTP is " + verId, "UTF-8");
                        URL url = new URL("https://fast2sms.com" + FAST2SMS_KEY + "&route=q&message=" + msg + "&flash=0&numbers=" + targetPhone);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("GET");
                        int code = conn.getResponseCode();
                        BufferedReader br = new BufferedReader(new InputStreamReader(code == 200 ? conn.getInputStream() : conn.getErrorStream()));
                        StringBuilder res = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) res.append(line);
                        br.close();
                        String response = res.toString();
                        runOnUiThread(() -> {
                            btn.setEnabled(true);
                            if (response.contains("\"return\":true")) {
                                etOtp.setVisibility(View.VISIBLE);
                                btn.setText("Verify OTP ✓");
                                Toast.makeText(MainActivity.this, "OTP Sent to " + targetPhone, Toast.LENGTH_SHORT).show();
                            } else {
                                btn.setText("Send SMS OTP ➔");
                                Toast.makeText(MainActivity.this, "SMS Error: " + response, Toast.LENGTH_LONG).show();
                            }
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            btn.setEnabled(true);
                            btn.setText("Send SMS OTP ➔");
                            Toast.makeText(MainActivity.this, "Network Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                    }
                }).start();
            } else {
                String code = etOtp.getText().toString().trim();
                if (code.equals(verId)) {
                    prefs.edit().putString("name", name).putString("phone", cleanPhone).apply();
                    buildStore();
                } else {
                    Toast.makeText(this, "Wrong OTP! Please check SMS.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        root.addView(badge); root.addView(title); root.addView(etName); root.addView(etPhone); root.addView(etOtp); root.addView(btn);
        setContentView(root);
    }

    private void buildStore() {
        String cName = prefs.getString("name", "Customer"), cPhone = prefs.getString("phone", "");
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.parseColor("#F1F3F6"));

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL); header.setBackgroundColor(Color.parseColor("#FFC107")); header.setPadding(24, 24, 24, 22);
        LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);

        TextView logo = new TextView(this); logo.setText("BB"); logo.setTextColor(Color.parseColor("#FFC107")); logo.setTextSize(18);
        logo.setTypeface(null, Typeface.BOLD); logo.setPadding(18, 10, 18, 10); logo.setBackground(roundBg("#1A1A1A", 16));
        logo.setOnClickListener(v -> { if (++taps >= 5) { taps = 0; openAdminPin(); } });

        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(14, 0, 0, 0); col.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        TextView t1 = new TextView(this); t1.setText("BB MART"); t1.setTextColor(Color.parseColor("#1A1A1A")); t1.setTextSize(20); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText("✓ " + cName + " • " + cPhone); t2.setTextColor(Color.parseColor("#1B5E20")); t2.setTextSize(11); t2.setTypeface(null, Typeface.BOLD);
        col.addView(t1); col.addView(t2);

        Button bHelp = new Button(this); bHelp.setText("📞 Help"); bHelp.setTextSize(11); bHelp.setAllCaps(false); bHelp.setBackground(roundBg("#FFFFFF", 14)); bHelp.setTextColor(Color.BLACK);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, 80); hp.setMargins(0, 0, 10, 0); bHelp.setLayoutParams(hp);
        bHelp.setOnClickListener(v -> showHelp());

        Button bOrd = new Button(this); bOrd.setText("📦 Orders"); bOrd.setTextSize(11); bOrd.setAllCaps(false); bOrd.setBackground(roundBg("#1A1A1A", 14)); bOrd.setTextColor(Color.WHITE);
        bOrd.setLayoutParams(new LinearLayout.LayoutParams(-2, 80)); bOrd.setOnClickListener(v -> showMyOrders(cPhone));

        top.addView(logo); top.addView(col); top.addView(bHelp); top.addView(bOrd);

        EditText search = new EditText(this); search.setHint("🔍 Search Shirts, Kurtis, Shoes, Watches..."); search.setHintTextColor(Color.GRAY);
        search.setTextColor(Color.BLACK); search.setTextSize(14); search.setBackground(roundBg("#FFFFFF", 16)); search.setPadding(24, 18, 24, 18);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2); sp.setMargins(0, 16, 0, 0); search.setLayoutParams(sp);
        header.addView(top); header.addView(search); root.addView(header);

        HorizontalScrollView catSc = new HorizontalScrollView(this); catSc.setHorizontalScrollBarEnabled(false); catSc.setBackgroundColor(Color.WHITE); catSc.setPadding(12, 14, 12, 14);
        LinearLayout catRow = new LinearLayout(this);
        for (String cat : new String[]{"All", "Men's Wear", "Girls' Wear", "Footwear", "Sunglasses", "Cosmetics", "Bags", "Lifestyle", "Kitchen"}) {
            Button b = new Button(this); b.setText(cat); b.setTextSize(12); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
            GradientDrawable cb = roundBg("#FFF8E1", 32); cb.setStroke(2, Color.parseColor("#FFC107")); b.setBackground(cb); b.setTextColor(Color.BLACK);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, 78); bp.setMargins(8, 0, 8, 0); b.setLayoutParams(bp); b.setPadding(24, 0, 24, 0);
            b.setOnClickListener(v -> { selCat = cat; renderGrid(); });
            catRow.addView(b);
        }
        catSc.addView(catRow); root.addView(catSc);

        ScrollView sc = new ScrollView(this); sc.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bnr = new LinearLayout(this); bnr.setOrientation(LinearLayout.VERTICAL); bnr.setBackground(roundBg("#1A1A1A", 20)); bnr.setPadding(28, 22, 28, 22);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2); blp.setMargins(16, 16, 16, 8); bnr.setLayoutParams(blp);
        TextView bt = new TextView(this); bt.setText("⚡ BB MART BIG SAVING DAYS"); bt.setTextColor(Color.parseColor("#FFC107")); bt.setTextSize(16); bt.setTypeface(null, Typeface.BOLD);
        TextView bs = new TextView(this); bs.setText("Up to 60% OFF • Free Delivery • 7 Days Easy Return • COD & UPI"); bs.setTextColor(Color.WHITE); bs.setTextSize(11);
        bnr.addView(bt); bnr.addView(bs); body.addView(bnr);

        productBox = new LinearLayout(this); productBox.setOrientation(LinearLayout.VERTICAL); productBox.setPadding(12, 8, 12, 20);
        body.addView(productBox); sc.addView(body); root.addView(sc);

        btnCart = new Button(this); btnCart.setText("🛒 VIEW CART (0 ITEMS)  •  ₹0"); btnCart.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnCart.setTextColor(Color.parseColor("#FFC107")); btnCart.setTextSize(15); btnCart.setTypeface(null, Typeface.BOLD); btnCart.setPadding(24, 28, 24, 28);
        btnCart.setOnClickListener(v -> openCart()); root.addView(btnCart);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { query = s.toString().toLowerCase().trim(); renderGrid(); }
            public void afterTextChanged(Editable s) {}
        });

        setContentView(root);
        syncCloud();
    }

    private void syncCloud() {
        dbProd.addValueEventListener(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot snap) {
                if (!snap.exists()) { seedDefaults(); return; }
                allProducts.clear();
                for (DataSnapshot d : snap.getChildren()) { Product p = d.getValue(Product.class); if (p != null) allProducts.add(p); }
                updateCartBtn(); renderGrid();
            }
            public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void seedDefaults() {
        Product[] list = {
            new Product("p01", "Premium Cotton Casual Shirt", "Men's Wear", 499, 999, img("1596755094514-f87e34085b2c"), "Slim Fit • Pure Cotton", "4.5", false),
            new Product("p02", "Men's Slim Fit Denim Jeans", "Men's Wear", 799, 1499, img("1542272604-787c3835535d"), "Stretchable • Dark Indigo", "4.4", false),
            new Product("p03", "Classic Polo Collar T-Shirt", "Men's Wear", 399, 799, img("1521572163474-6864f9cf17ab"), "Breathable Pique Fabric", "4.3", false),
            new Product("p04", "Designer Printed Kurti Set", "Girls' Wear", 599, 1299, img("1583391733956-6c78276477e2"), "Soft Rayon • Festive Wear", "4.6", false),
            new Product("p05", "Stylish Women's Floral Top", "Girls' Wear", 399, 799, img("1564257631407-4deb1f99d992"), "Soft Georgette • Trendy", "4.3", false),
            new Product("p06", "Ethnic Anarkali Gown Dress", "Girls' Wear", 899, 1899, img("1595777457583-95e059d581b8"), "Party Wear • Premium Silk", "4.7", false),
            new Product("p07", "Air Cushion Running Shoes", "Footwear", 899, 1999, img("1542291026-7eec264c27ff"), "Ultra Lightweight • Comfort", "4.7", false),
            new Product("p08", "Men's Casual White Sneakers", "Footwear", 749, 1499, img("1525966222134-fcfa99b8ae77"), "Anti-Slip Sole • Stylish", "4.5", false),
            new Product("p09", "Women's Comfort Flat Sandals", "Footwear", 449, 899, img("1543163521-1bf539c55dd2"), "Soft Cushion • Daily Wear", "4.4", false),
            new Product("p10", "UV Protected Aviator Sunglasses", "Sunglasses", 299, 699, img("1511499767150-a48a237f0083"), "100% Polarized • Metal Frame", "4.4", false),
            new Product("p11", "Retro Square Black Wayfarer", "Sunglasses", 349, 799, img("1572635196237-14b3f281503f"), "UV400 Lens • Unisex Style", "4.5", false),
            new Product("p12", "Herbal Glow Facial & Care Kit", "Cosmetics", 349, 699, img("1596462502278-27bfdc403348"), "Natural Extracts • All Skin", "4.5", false),
            new Product("p13", "Matte Liquid Lipstick Combo", "Cosmetics", 299, 599, img("1586495777744-4413f21062fa"), "Long Lasting • Waterproof", "4.6", false),
            new Product("p14", "Vitamin C Face Serum 30ml", "Cosmetics", 279, 549, img("1620916566398-39f1143ab7be"), "Skin Brightening • Pure Glow", "4.4", false),
            new Product("p15", "Waterproof College Backpack", "Bags", 649, 1299, img("1553062407-98eeb64c6a62"), "30L Capacity • Laptop Sleeve", "4.6", false),
            new Product("p16", "Women's Stylish Leather Handbag", "Bags", 799, 1599, img("1584917865442-de89df76afd3"), "Spacious • Premium Finish", "4.5", false),
            new Product("p17", "Smart Fitness Watch Pro", "Lifestyle", 999, 2499, img("1523275335684-37898b6baf30"), "Heart Rate • 7 Days Battery", "4.5", false),
            new Product("p18", "Wireless Bluetooth Earbuds", "Lifestyle", 799, 1999, img("1590658268037-6bf12165a8df"), "Deep Bass • 24Hr Playtime", "4.6", false),
            new Product("p19", "Men's Classic Leather Wallet", "Lifestyle", 349, 699, img("1627123424574-724758594e93"), "RFID Protected • Gift Box", "4.4", false),
            new Product("p20", "Non-Stick Cookware Set (3 Pc)", "Kitchen", 1199, 2299, img("1584990347449-fd98bc063110"), "Induction Base • PFOA Free", "4.4", false),
            new Product("p21", "Stainless Steel Vacuum Flask", "Kitchen", 399, 799, img("1602143407151-7111542de6e8"), "24Hr Hot & Cold • 1 Litre", "4.6", false),
            new Product("p22", "Electric Mini Chopper & Mixer", "Kitchen", 549, 1099, img("1570222094114-d054a817e56b"), "USB Rechargeable • Fast Cut", "4.5", false)
        };
        for (Product p : list) dbProd.child(p.id).setValue(p);
    }

    private Product byId(String id) { for (Product p : allProducts) if (p.id.equals(id)) return p; return null; }

    private void renderGrid() {
        productBox.removeAllViews();
        List<Product> list = new ArrayList<>();
        Map<String, Integer> cc = new HashMap<>();
        for (Product p : allProducts) {
            if (!query.isEmpty() && !p.name.toLowerCase().contains(query) && !p.category.toLowerCase().contains(query)) continue;
            if (selCat.equals("All")) {
                int c = cc.getOrDefault(p.category, 0);
                if (c < 2) { list.add(p); cc.put(p.category, c + 1); }
            } else if (p.category.equalsIgnoreCase(selCat)) list.add(p);
        }
        for (int i = 0; i < list.size(); i += 2) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setWeightSum(2f);
            row.addView(makeCard(list.get(i)));
            if (i + 1 < list.size()) row.addView(makeCard(list.get(i + 1)));
            else { Space s = new Space(this); s.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f)); row.addView(s); }
            productBox.addView(row);
        }
    }

    private MaterialCardView makeCard(Product p) {
        MaterialCardView card = new MaterialCardView(this); card.setRadius(16); card.setCardElevation(3); card.setCardBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f); cp.setMargins(8, 8, 8, 8); card.setLayoutParams(cp);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);

        FrameLayout fr = new FrameLayout(this); fr.setLayoutParams(new LinearLayout.LayoutParams(-1, 330)); fr.setBackgroundColor(Color.parseColor("#FFF8E1"));
        ImageView iv = new ImageView(this); iv.setLayoutParams(new FrameLayout.LayoutParams(-1, -1)); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadImg(p.imageUrl, iv);

        int off = (p.mrp > p.price) ? ((p.mrp - p.price) * 100 / p.mrp) : 20;
        TextView ob = new TextView(this); ob.setText(off + "% OFF"); ob.setTextColor(Color.WHITE); ob.setTextSize(10); ob.setTypeface(null, Typeface.BOLD);
        ob.setPadding(12, 6, 12, 6); ob.setBackground(roundBg("#2E7D32", 8));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2); bl.setMargins(12, 12, 0, 0); ob.setLayoutParams(bl);
        fr.addView(iv); fr.addView(ob); fr.setOnClickListener(v -> showDetail(p));

        LinearLayout info = new LinearLayout(this); info.setOrientation(LinearLayout.VERTICAL); info.setPadding(14, 12, 14, 14);
        TextView nm = new TextView(this); nm.setText(p.name); nm.setTextSize(13); nm.setTypeface(null, Typeface.BOLD); nm.setTextColor(Color.BLACK);
        nm.setMaxLines(2); nm.setEllipsize(TextUtils.TruncateAt.END); nm.setOnClickListener(v -> showDetail(p));

        TextView rt = new TextView(this); rt.setText(p.rating + " ★ • Free Delivery"); rt.setTextSize(10); rt.setTextColor(Color.parseColor("#2E7D32"));

        LinearLayout pr = new LinearLayout(this); pr.setOrientation(LinearLayout.HORIZONTAL);
        TextView tp = new TextView(this); tp.setText("₹" + p.price + " "); tp.setTextSize(15); tp.setTypeface(null, Typeface.BOLD); tp.setTextColor(Color.BLACK);
        TextView tm = new TextView(this); tm.setText("₹" + p.mrp); tm.setTextSize(11); tm.setTextColor(Color.GRAY); tm.setPaintFlags(tm.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        pr.addView(tp); pr.addView(tm);

        int qty = cart.getOrDefault(p.id, 0);
        LinearLayout act = new LinearLayout(this); act.setOrientation(LinearLayout.HORIZONTAL); act.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, 76); al.setMargins(0, 10, 0, 0); act.setLayoutParams(al);

        if (!p.isLive) {
            Button b = new Button(this); b.setText("⏳ COMING SOON"); b.setTextSize(10); b.setTypeface(null, Typeface.BOLD);
            b.setBackground(roundBg("#E0E0E0", 12)); b.setTextColor(Color.DKGRAY); b.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            b.setOnClickListener(v -> Toast.makeText(this, "जल्द ही उपलब्ध होगा!", Toast.LENGTH_SHORT).show());
            act.addView(b);
        } else if (qty == 0) {
            Button b = new Button(this); b.setText("+ ADD TO CART"); b.setTextSize(11); b.setTypeface(null, Typeface.BOLD);
            b.setBackground(roundBg("#FFC107", 12)); b.setTextColor(Color.BLACK); b.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            b.setOnClickListener(v -> { cart.put(p.id, 1); updateCartBtn(); renderGrid(); });
            act.addView(b);
        } else {
            act.setBackground(roundBg("#1A1A1A", 12));
            Button bm = new Button(this); bm.setText("−"); bm.setTextColor(Color.parseColor("#FFC107")); bm.setBackgroundColor(Color.TRANSPARENT);
            bm.setOnClickListener(v -> { if (qty <= 1) cart.remove(p.id); else cart.put(p.id, qty - 1); updateCartBtn(); renderGrid(); });
            TextView tq = new TextView(this); tq.setText(String.valueOf(qty)); tq.setTextColor(Color.WHITE); tq.setTypeface(null, Typeface.BOLD); tq.setPadding(20, 0, 20, 0);
            Button bp = new Button(this); bp.setText("+"); bp.setTextColor(Color.parseColor("#FFC107")); bp.setBackgroundColor(Color.TRANSPARENT);
            bp.setOnClickListener(v -> { cart.put(p.id, qty + 1); updateCartBtn(); renderGrid(); });
            act.addView(bm); act.addView(tq); act.addView(bp);
        }

        info.addView(nm); info.addView(rt); info.addView(pr); info.addView(act);
        col.addView(fr); col.addView(info); card.addView(col);
        return card;
    }

    private void showDetail(Product p) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(32, 24, 32, 24);
        ImageView iv = new ImageView(this); iv.setLayoutParams(new LinearLayout.LayoutParams(-1, 440)); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadImg(p.imageUrl, iv);
        TextView tv = new TextView(this); tv.setText("\n" + p.name + "\n(" + p.category + ")\nPrice: ₹" + p.price + " (MRP ₹" + p.mrp + ")\n\n" + p.desc);
        box.addView(iv); box.addView(tv);
        AlertDialog.Builder d = new AlertDialog.Builder(this).setTitle("Product Details").setView(box).setNegativeButton("Close", null);
        if (p.isLive) d.setPositiveButton("Add to Cart", (a, b) -> { cart.put(p.id, cart.getOrDefault(p.id, 0) + 1); updateCartBtn(); renderGrid(); });
        else d.setPositiveButton("⏳ Coming Soon", null);
        d.show();
    }

    private void loadImg(String u, ImageView iv) {
        if (imgCache.containsKey(u)) { iv.setImageBitmap(imgCache.get(u)); return; }
        iv.setImageResource(android.R.drawable.ic_menu_gallery);
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
                c.setInstanceFollowRedirects(true); c.setRequestProperty("User-Agent", "Mozilla/5.0");
                Bitmap b = BitmapFactory.decodeStream(c.getInputStream());
                if (b != null) { imgCache.put(u, b); runOnUiThread(() -> iv.setImageBitmap(b)); }
            } catch (Exception ignored) {}
        }).start();
    }

    private void showHelp() {
        new AlertDialog.Builder(this).setTitle("📞 BB MART 24/7 Support")
            .setMessage("Helpline: " + HELPLINE + "\nUPI ID: " + UPI_ID + "\n7 Days Easy Return Policy")
            .setPositiveButton("📞 Call", (d, w) -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + HELPLINE))))
            .setNeutralButton("💬 WhatsApp", (d, w) -> sendWA("Hello BB MART Support"))
            .setNegativeButton("Close", null).show();
    }

    private void updateCartBtn() {
        int c = 0, t = 0;
        for (Map.Entry<String, Integer> e : cart.entrySet()) { Product p = byId(e.getKey()); if (p != null) { c += e.getValue(); t += p.price * e.getValue(); } }
        btnCart.setText("🛒 VIEW CART (" + c + " ITEMS)  •  ₹" + t);
    }

    private void openCart() {
        if (cart.isEmpty()) { Toast.makeText(this, "Cart is empty!", Toast.LENGTH_SHORT).show(); return; }
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(36, 20, 36, 20);
        StringBuilder sb = new StringBuilder(), il = new StringBuilder();
        int tot = 0;
        for (Map.Entry<String, Integer> e : cart.entrySet()) {
            Product p = byId(e.getKey()); if (p == null) continue;
            int sub = p.price * e.getValue(); tot += sub;
            String ln = p.name + " x" + e.getValue() + " = ₹" + sub;
            sb.append("• ").append(ln).append("\n"); il.append(ln).append(", ");
        }
        sb.append("\nTotal: ₹").append(tot).append(" (Free Delivery)");
        TextView tv = new TextView(this); tv.setText(sb.toString()); box.addView(tv);

        EditText etAddr = new EditText(this); etAddr.setHint("Full Delivery Address & Pincode"); etAddr.setText(prefs.getString("addr", ""));
        RadioGroup rg = new RadioGroup(this);
        RadioButton r1 = new RadioButton(this); r1.setText("💵 Cash on Delivery (COD)"); r1.setId(1); r1.setChecked(true);
        RadioButton r2 = new RadioButton(this); r2.setText("📲 UPI (" + UPI_ID + ")"); r2.setId(2);
        rg.addView(r1); rg.addView(r2); box.addView(etAddr); box.addView(rg);

        final int fTot = tot; final String fItems = il.toString();
        new AlertDialog.Builder(this).setTitle("🛒 Checkout").setView(box)
            .setPositiveButton("Place Order", (d, w) -> {
                String ad = etAddr.getText().toString().trim();
                if (ad.isEmpty()) { Toast.makeText(this, "Enter Address!", Toast.LENGTH_SHORT).show(); return; }
                prefs.edit().putString("addr", ad).apply();
                String nm = prefs.getString("name", ""), ph = prefs.getString("phone", "");
                String oid = "BB" + (System.currentTimeMillis() % 100000);
                String dt = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                String pm = (rg.getCheckedRadioButtonId() == 2) ? "Online UPI (" + UPI_ID + ")" : "COD";

                Map<String, Object> od = new HashMap<>();
                od.put("id", oid); od.put("date", dt); od.put("name", nm); od.put("phone", ph);
                od.put("addr", ad); od.put("items", fItems); od.put("total", fTot); od.put("payMode", pm);
                dbOrd.child(oid).setValue(od);

                cart.clear(); updateCartBtn(); renderGrid();
                String msg = "*NEW ORDER - BB MART*\nID: *" + oid + "*\nName: *" + nm + "* (" + ph + ")\nAddr: " + ad + "\nItems: " + fItems + "\nTotal: *₹" + fTot + "* (" + pm + ")";
                new AlertDialog.Builder(this).setTitle("✅ Order Placed (" + oid + ")").setMessage("Total: ₹" + fTot + "\nPayment: " + pm)
                    .setPositiveButton("💬 WhatsApp", (x, y) -> sendWA(msg))
                    .setNeutralButton("📄 Invoice", (x, y) -> shareInvoice(oid, dt, nm, ph, ad, fItems, fTot, pm))
                    .setNegativeButton("Done", null).show();
                if (rg.getCheckedRadioButtonId() == 2) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay?pa=" + UPI_ID + "&pn=BBMART&am=" + fTot + "&cu=INR"))); } catch (Exception ignored) {}
                }
            }).setNeutralButton("Clear", (d, w) -> { cart.clear(); updateCartBtn(); renderGrid(); }).setNegativeButton("Cancel", null).show();
    }

    private void showMyOrders(String ph) {
        dbOrd.orderByChild("phone").equalTo(ph).addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot s) {
                if (!s.exists()) { Toast.makeText(MainActivity.this, "No orders yet!", Toast.LENGTH_SHORT).show(); return; }
                StringBuilder sb = new StringBuilder();
                for (DataSnapshot o : s.getChildren()) sb.append("📦 ").append(o.child("id").getValue()).append(" | ").append(o.child("date").getValue()).append("\nItems: ").append(o.child("items").getValue()).append("\nTotal: ₹").append(o.child("total").getValue()).append("\n\n");
                ScrollView sv = new ScrollView(MainActivity.this); TextView tv = new TextView(MainActivity.this); tv.setText(sb.toString()); tv.setPadding(36, 24, 36, 24); sv.addView(tv);
                new AlertDialog.Builder(MainActivity.this).setTitle("📦 My Live Orders").setView(sv).setPositiveButton("Close", null).show();
            }
            public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void shareInvoice(String id, String dt, String nm, String ph, String ad, String it, int tot, String pm) {
        try {
            Bitmap b = Bitmap.createBitmap(700, 750, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); c.drawColor(Color.WHITE);
            Paint p = new Paint(); p.setColor(Color.BLACK); p.setTextSize(26); p.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText("BB MART - OFFICIAL INVOICE", 40, 60, p); p.setTextSize(19); p.setTypeface(Typeface.DEFAULT);
            c.drawText("Order ID: " + id, 40, 120, p); c.drawText("Date: " + dt, 40, 160, p);
            c.drawText("Customer: " + nm + " (" + ph + ")", 40, 200, p); c.drawText("Address: " + ad, 40, 240, p);
            c.drawText("Payment: " + pm, 40, 280, p); c.drawText("Items: " + it, 40, 330, p);
            p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(24); c.drawText("Total Paid: ₹" + tot, 40, 410, p);
            File f = new File(getCacheDir(), "Invoice_" + id + ".png"); FileOutputStream out = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, out); out.close();
            Uri u = FileProvider.getUriForFile(this, "com.biggboss.mart.fileprovider", f);
            Intent i = new Intent(Intent.ACTION_SEND); i.setType("image/png"); i.putExtra(Intent.EXTRA_STREAM, u); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Share Invoice"));
        } catch (Exception ignored) {}
    }

    private void sendWA(String msg) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://api." + "whatsapp.com" + "/send?phone=" + WA_NUM + "&text=" + Uri.encode(msg)))); }
        catch (Exception e) { Toast.makeText(this, "WhatsApp not installed!", Toast.LENGTH_SHORT).show(); }
    }

    private void openAdminPin() {
        EditText ep = new EditText(this); ep.setHint("Admin PIN"); ep.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this).setTitle("🔐 BB MART Live Admin").setView(ep)
            .setPositiveButton("Unlock", (d, w) -> { if (PIN.equals(ep.getText().toString().trim())) openAdminPanel(); else Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show(); })
            .setNegativeButton("Cancel", null).show();
    }

    private void openAdminPanel() {
        ScrollView sv = new ScrollView(this); LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(24, 16, 24, 16);
        Button bOrd = new Button(this); bOrd.setText("📋 View All Live Customer Orders"); bOrd.setBackgroundColor(Color.parseColor("#1A1A1A")); bOrd.setTextColor(Color.WHITE);
        bOrd.setOnClickListener(v -> showAllOrders()); root.addView(bOrd);

        Button bAdd = new Button(this); bAdd.setText("➕ Add New Cloud Product"); bAdd.setBackgroundColor(Color.parseColor("#FFC107"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 12, 0, 12); bAdd.setLayoutParams(lp);
        bAdd.setOnClickListener(v -> addCloudProduct()); root.addView(bAdd);

        for (Product p : allProducts) {
            Switch sw = new Switch(this); sw.setText(p.name + " (₹" + p.price + ") [" + p.category + "]"); sw.setChecked(p.isLive);
            sw.setOnCheckedChangeListener((btn, chk) -> { p.isLive = chk; dbProd.child(p.id).child("isLive").setValue(chk); });
            root.addView(sw);
        }
        sv.addView(root);
        new AlertDialog.Builder(this).setTitle("🎛 Live Cloud Admin").setView(sv).setPositiveButton("Done", null).show();
    }

    private void showAllOrders() {
        dbOrd.addListenerForSingleValueEvent(new ValueEventListener() {
            public void onDataChange(@NonNull DataSnapshot s) {
                if (!s.exists()) { Toast.makeText(MainActivity.this, "No orders yet!", Toast.LENGTH_SHORT).show(); return; }
                StringBuilder sb = new StringBuilder();
                for (DataSnapshot o : s.getChildren()) sb.append("📦 ").append(o.child("id").getValue()).append(" | ").append(o.child("name").getValue()).append(" (").append(o.child("phone").getValue()).append(")\nAddr: ").append(o.child("addr").getValue()).append("\nItems: ").append(o.child("items").getValue()).append("\nTotal: ₹").append(o.child("total").getValue()).append(" (").append(o.child("payMode").getValue()).append(")\n\n");
                ScrollView sv = new ScrollView(MainActivity.this); TextView tv = new TextView(MainActivity.this); tv.setText(sb.toString()); tv.setPadding(36, 24, 36, 24); sv.addView(tv);
                new AlertDialog.Builder(MainActivity.this).setTitle("📋 All Live Orders").setView(sv).setPositiveButton("Close", null).show();
            }
            public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void addCloudProduct() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(32, 20, 32, 20);
        EditText en = new EditText(this); en.setHint("Product Name");
        EditText ec = new EditText(this); ec.setHint("Category (e.g. Men's Wear)");
        EditText ep = new EditText(this); ep.setHint("Price (₹)"); ep.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText em = new EditText(this); em.setHint("MRP (₹)"); em.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText ei = new EditText(this); ei.setHint("Image URL (Optional)");
        EditText ed = new EditText(this); ed.setHint("Description");
        box.addView(en); box.addView(ec); box.addView(ep); box.addView(em); box.addView(ei); box.addView(ed);
        new AlertDialog.Builder(this).setTitle("➕ Add Cloud Product").setView(box)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    String u = ei.getText().toString().trim(); if (u.isEmpty()) u = img("1523275335684-37898b6baf30");
                    String id = "p" + System.currentTimeMillis();
                    dbProd.child(id).setValue(new Product(id, en.getText().toString().trim(), ec.getText().toString().trim(), Integer.parseInt(ep.getText().toString().trim()), Integer.parseInt(em.getText().toString().trim()), u, ed.getText().toString().trim(), "4.5", true));
                    Toast.makeText(this, "Saved to Cloud!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) { Toast.makeText(this, "Fill all fields!", Toast.LENGTH_SHORT).show(); }
            }).setNegativeButton("Cancel", null).show();
    }
}
