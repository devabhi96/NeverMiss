package com.nevermiss.common;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.Base64;

import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.aead.PredefinedAeadParameters;

public final class GenerateKeyset {

    private GenerateKeyset() {
    }

    public static void main(String[] args) throws Exception {
        AeadConfig.register();
        KeysetHandle handle = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM);
        String json = TinkJsonProtoKeysetFormat.serializeKeyset(handle, InsecureSecretKeyAccess.get());
        System.out.println("TOKEN_ENCRYPTION_KEYSET=" + Base64.getEncoder().encodeToString(json.getBytes(UTF_8)));
    }
}