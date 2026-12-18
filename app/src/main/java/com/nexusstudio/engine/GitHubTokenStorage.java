package com.nexusstudio.engine;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Stores GitHub credentials encrypted with an Android Keystore AES-GCM key.
 * Migrates legacy plaintext token entries on first read and removes them after success.
 */
public final class GitHubTokenStorage {
    private static final String PREFS = "GitHubPrefs";
    private static final String ENCRYPTED = "github_token_enc";
    private static final String LEGACY_TOKEN = "token";
    private static final String LEGACY_GITHUB_TOKEN = "github_token";
    private static final String KEY_ALIAS = "nexus_studio_github_token_v1";
    private static final String KEYSTORE = "AndroidKeyStore";

    private GitHubTokenStorage() {}

    public static synchronized String getToken(Context context) {
        if (context == null) return "";
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String encrypted = prefs.getString(ENCRYPTED, "");
        if (encrypted != null && !encrypted.isEmpty()) {
            try { return decrypt(encrypted); } catch (Exception ignored) { return ""; }
        }
        String legacy = prefs.getString(LEGACY_GITHUB_TOKEN, "");
        if (legacy == null || legacy.trim().isEmpty()) legacy = prefs.getString(LEGACY_TOKEN, "");
        if (legacy == null || legacy.trim().isEmpty()) return "";
        try { saveToken(context, legacy.trim()); return legacy.trim(); }
        catch (Exception ignored) { return ""; }
    }

    public static synchronized void saveToken(Context context, String token) throws Exception {
        if (context == null) throw new IllegalArgumentException("Context is required");
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String value = token == null ? "" : token.trim();
        if (value.isEmpty()) {
            prefs.edit().remove(ENCRYPTED).remove(LEGACY_TOKEN).remove(LEGACY_GITHUB_TOKEN).apply();
            return;
        }
        prefs.edit().putString(ENCRYPTED, encrypt(value))
                .remove(LEGACY_TOKEN).remove(LEGACY_GITHUB_TOKEN).apply();
    }

    private static SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance(KEYSTORE);
        store.load(null);
        java.security.Key existing = store.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build());
        return generator.generateKey();
    }

    private static String encrypt(String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] body = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        byte[] combined = new byte[iv.length + body.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(body, 0, combined, iv.length, body.length);
        return Base64.encodeToString(combined, Base64.NO_WRAP);
    }

    private static String decrypt(String value) throws Exception {
        byte[] combined = Base64.decode(value, Base64.NO_WRAP);
        if (combined.length <= 12) throw new IllegalArgumentException("Invalid encrypted token");
        byte[] iv = new byte[12];
        byte[] body = new byte[combined.length - 12];
        System.arraycopy(combined, 0, iv, 0, 12);
        System.arraycopy(combined, 12, body, 0, body.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(body), StandardCharsets.UTF_8);
    }
}
