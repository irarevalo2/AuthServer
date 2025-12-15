package com.auth.server.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.UUID;

/**
 * Configuración para generar y cargar las llaves RSA utilizadas para firmar los JWT.
 * Las llaves se almacenan en archivos para que sean consistentes entre reinicios.
 */
@Configuration
@Slf4j
public class JwkConfig {

    private static final String PRIVATE_KEY_PATH = "src/main/resources/keys/private-key.pem";
    private static final String PUBLIC_KEY_PATH = "src/main/resources/keys/public-key.pem";

    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        try {
            KeyPair keyPair = loadOrGenerateKeyPair();
            RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
            RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
            
            RSAKey rsaKey = new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(UUID.randomUUID().toString())
                    .build();
            
            JWKSet jwkSet = new JWKSet(rsaKey);
            return new ImmutableJWKSet<>(jwkSet);
        } catch (Exception e) {
            log.error("Error al cargar o generar llaves RSA", e);
            throw new RuntimeException("No se pudo configurar JWKSource", e);
        }
    }

    /**
     * Carga las llaves RSA desde archivos o las genera si no existen.
     */
    private KeyPair loadOrGenerateKeyPair() throws Exception {
        File privateKeyFile = new File(PRIVATE_KEY_PATH);
        File publicKeyFile = new File(PUBLIC_KEY_PATH);

        if (privateKeyFile.exists() && publicKeyFile.exists()) {
            log.info("Cargando llaves RSA existentes desde archivos");
            return loadKeyPair();
        } else {
            log.info("Generando nuevas llaves RSA y guardándolas en archivos");
            return generateAndSaveKeyPair();
        }
    }

    /**
     * Carga las llaves RSA desde los archivos PEM.
     */
    private KeyPair loadKeyPair() throws Exception {
        // Leer llave privada
        String privateKeyPEM = new String(Files.readAllBytes(Paths.get(PRIVATE_KEY_PATH)))
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        
        byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyPEM);
        PKCS8EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        PrivateKey privateKey = keyFactory.generatePrivate(privateKeySpec);

        // Leer llave pública
        String publicKeyPEM = new String(Files.readAllBytes(Paths.get(PUBLIC_KEY_PATH)))
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        
        byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyPEM);
        X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(publicKeyBytes);
        PublicKey publicKey = keyFactory.generatePublic(publicKeySpec);

        return new KeyPair(publicKey, privateKey);
    }

    /**
     * Genera un nuevo par de llaves RSA y las guarda en archivos PEM.
     */
    private KeyPair generateAndSaveKeyPair() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();

        // Asegurar que el directorio existe
        new File("src/main/resources/keys").mkdirs();

        // Guardar llave privada
        saveKeyToFile(keyPair.getPrivate(), PRIVATE_KEY_PATH, "PRIVATE KEY");

        // Guardar llave pública
        saveKeyToFile(keyPair.getPublic(), PUBLIC_KEY_PATH, "PUBLIC KEY");

        log.info("Llaves RSA generadas y guardadas exitosamente");
        return keyPair;
    }

    /**
     * Guarda una llave en formato PEM.
     */
    private void saveKeyToFile(Key key, String filePath, String keyType) throws Exception {
        String base64Key = Base64.getEncoder().encodeToString(key.getEncoded());
        
        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write("-----BEGIN " + keyType + "-----\n");
            
            // Dividir en líneas de 64 caracteres
            for (int i = 0; i < base64Key.length(); i += 64) {
                int end = Math.min(i + 64, base64Key.length());
                writer.write(base64Key.substring(i, end) + "\n");
            }
            
            writer.write("-----END " + keyType + "-----\n");
        }
    }
}

