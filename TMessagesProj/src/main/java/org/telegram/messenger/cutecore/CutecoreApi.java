package org.telegram.messenger.cutecore;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class CutecoreApi {
    public static final String DB = "https://cutecorescript-37e32-default-rtdb.firebaseio.com";
    public static final String API_KEY = "AIzaSyBuhXD5axuzgI7OYelpebtD_-5NDJmOxIA";

    private static String idToken, uid, refreshToken;

    public static void load(Context c) {
        SharedPreferences p = c.getSharedPreferences("cutecore", 0);
        refreshToken = p.getString("rt", null);
        uid = p.getString("uid", null);
    }

    private static void save(Context c) {
        c.getSharedPreferences("cutecore", 0).edit()
            .putString("rt", refreshToken).putString("uid", uid).apply();
    }

    public static String getUid() { return uid; }

    private static String http(String method, String url, String body) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setRequestMethod(method);
        con.setConnectTimeout(15000);
        con.setReadTimeout(15000);
        if (body != null) {
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json");
            try (OutputStream o = con.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
        }
        int code = con.getResponseCode();
        InputStream in = code < 400 ? con.getInputStream() : con.getErrorStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096]; int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        String res = bo.toString("UTF-8");
        if (code >= 400) throw new Exception(res);
        return res;
    }

    public static void signIn(Context c) throws Exception {
        if (refreshToken != null) {
            String r = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + API_KEY,
                "{\"grant_type\":\"refresh_token\",\"refresh_token\":\"" + refreshToken + "\"}");
            JSONObject j = new JSONObject(r);
            idToken = j.getString("id_token");
            refreshToken = j.getString("refresh_token");
            uid = j.getString("user_id");
        } else {
            String r = http("POST", "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=" + API_KEY,
                "{\"returnSecureToken\":true}");
            JSONObject j = new JSONObject(r);
            idToken = j.getString("idToken");
            refreshToken = j.getString("refreshToken");
            uid = j.getString("localId");
        }
        save(c);
    }

    public static String get(String path) throws Exception {
        return http("GET", DB + "/" + path + ".json?auth=" + idToken, null);
    }

    public static void put(String path, String json) throws Exception {
        http("PUT", DB + "/" + path + ".json?auth=" + idToken, json);
    }

    public static String normalizePhone(String raw) {
        String d = raw.replaceAll("\\D", "");
        if (d.length() == 10) d = "7" + d;
        if (d.length() == 11 && d.startsWith("8")) d = "7" + d.substring(1);
        if (d.length() == 11 && d.startsWith("7999")) return d;
        return null;
    }

    public static void claimPhone(String phone, String code) throws Exception {
        JSONObject o = new JSONObject();
        o.put("uid", uid);
        o.put("code", code);
        put("claims/" + phone, o.toString());
    }
}
