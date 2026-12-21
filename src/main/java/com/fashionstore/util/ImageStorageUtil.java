package com.fashionstore.util;

import com.fashionstore.config.AppConfig;
import com.fashionstore.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

/**
 * Validates uploaded product images, generates optimized thumbnails, and persists them either
 * to local disk (UPLOAD_DIR) or an S3-compatible object store when S3 env variables are configured.
 */
public final class ImageStorageUtil {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageUtil.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final int THUMB_MAX_WIDTH = 360;
    private static final int THUMB_MAX_HEIGHT = 480;

    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    public record StoredImage(String primaryUrl, String thumbnailUrl) {
    }

    private ImageStorageUtil() {
    }

    public static StoredImage storeUploadedImage(InputStream stream, String contentType, long size) throws IOException {
        if (stream == null || size <= 0) {
            throw new ValidationException("Uploaded image cannot be empty");
        }
        if (size > MAX_BYTES) {
            throw new ValidationException("Image size must not exceed 5 MB");
        }
        String normalizedType = contentType != null ? contentType.toLowerCase().trim() : "";
        if (!ALLOWED_TYPES.contains(normalizedType)) {
            throw new ValidationException("Only JPG, PNG, and WEBP images are allowed");
        }

        byte[] rawBytes = stream.readNBytes((int) MAX_BYTES + 1);
        if (rawBytes.length == 0 || rawBytes.length > MAX_BYTES) {
            throw new ValidationException("Image size is invalid or exceeds 5 MB");
        }

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(rawBytes));
        if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0) {
            throw new ValidationException("Uploaded file is not a valid image");
        }

        String ext = "image/png".equals(normalizedType) ? "png" : "jpg";
        byte[] mainOut = "png".equals(ext) ? rawBytes : encodeJpeg(decoded);
        byte[] thumbOut = encodeJpeg(scaleToFit(decoded, THUMB_MAX_WIDTH, THUMB_MAX_HEIGHT));

        String token = UUID.randomUUID().toString().replace("-", "");
        String mainFilename = "prod_" + token + "." + ext;
        String thumbFilename = "thumb_" + token + ".jpg";

        if (isS3Configured()) {
            String mainUrl = uploadToS3(mainFilename, mainOut, "png".equals(ext) ? "image/png" : "image/jpeg");
            String thumbUrl = uploadToS3(thumbFilename, thumbOut, "image/jpeg");
            return new StoredImage(mainUrl, thumbUrl);
        }

        Path uploadRoot = resolveUploadRoot();
        Files.createDirectories(uploadRoot);
        Files.write(uploadRoot.resolve(mainFilename).normalize(), mainOut);
        Files.write(uploadRoot.resolve(thumbFilename).normalize(), thumbOut);
        return new StoredImage("/uploads/" + mainFilename, "/uploads/" + thumbFilename);
    }

    public static Path resolveUploadRoot() {
        return Paths.get(AppConfig.get("UPLOAD_DIR", "./uploads")).toAbsolutePath().normalize();
    }

    public static String thumbnailPathFor(String primaryUrl) {
        if (primaryUrl == null || primaryUrl.isBlank()) {
            return primaryUrl;
        }
        if (primaryUrl.contains("/prod_")) {
            int dot = primaryUrl.lastIndexOf('.');
            String base = primaryUrl.replace("/prod_", "/thumb_");
            return dot > base.lastIndexOf('/') ? base.substring(0, base.lastIndexOf('.')) + ".jpg" : base;
        }
        return primaryUrl;
    }

    public static String resolveDisplayPath(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return "/assets/images/men.jpg";
        }
        String trimmed = imageUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("/")) {
            return trimmed;
        }
        return "/assets/images/" + trimmed;
    }

    private static BufferedImage scaleToFit(BufferedImage src, int maxW, int maxH) {
        double scale = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        scale = Math.min(1.0, scale);
        int targetW = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(src.getHeight() * scale));

        BufferedImage out = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.dispose();
        return out;
    }

    private static byte[] encodeJpeg(BufferedImage img) throws IOException {
        BufferedImage rgb = img;
        if (img.getType() != BufferedImage.TYPE_INT_RGB) {
            rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.drawImage(img, 0, 0, java.awt.Color.WHITE, null);
            g.dispose();
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(rgb, "jpg", baos);
        return baos.toByteArray();
    }

    private static boolean isS3Configured() {
        return !AppConfig.get("S3_ENDPOINT", "").isBlank()
                && !AppConfig.get("S3_BUCKET", "").isBlank()
                && !AppConfig.get("S3_ACCESS_KEY", "").isBlank()
                && !AppConfig.get("S3_SECRET_KEY", "").isBlank();
    }

    private static String uploadToS3(String objectKey, byte[] data, String contentType) throws IOException {
        String endpoint = AppConfig.get("S3_ENDPOINT", "").replaceAll("/+$", "");
        String bucket = AppConfig.get("S3_BUCKET", "");
        String accessKey = AppConfig.get("S3_ACCESS_KEY", "");
        String secretKey = AppConfig.get("S3_SECRET_KEY", "");
        String region = AppConfig.get("S3_REGION", "ap-south-1");

        String urlStr = endpoint + "/" + bucket + "/" + objectKey;
        URI uri = URI.create(urlStr);
        String host = uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
        String path = uri.getRawPath();

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        String amzDate = now.format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"));
        String dateStamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String payloadHash = sha256Hex(data);

        String canonicalHeaders = "content-type:" + contentType + "\nhost:" + host
                + "\nx-amz-content-sha256:" + payloadHash + "\nx-amz-date:" + amzDate + "\n";
        String signedHeaders = "content-type;host;x-amz-content-sha256;x-amz-date";
        String canonicalRequest = "PUT\n" + path + "\n\n" + canonicalHeaders + "\n" + signedHeaders + "\n" + payloadHash;
        String scope = dateStamp + "/" + region + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n" + amzDate + "\n" + scope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));

        byte[] signingKey = getSignatureKey(secretKey, dateStamp, region, "s3");
        String signature = HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign));
        String authHeader = "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + scope
                + ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

        try {
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(data))
                    .header("Content-Type", contentType)
                    .header("x-amz-content-sha256", payloadHash)
                    .header("x-amz-date", amzDate)
                    .header("Authorization", authHeader)
                    .build();
            HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IOException("S3 upload failed HTTP " + resp.statusCode() + ": " + resp.body());
            }
            log.info("Uploaded image object={} to S3 bucket={}", objectKey, bucket);
            return urlStr;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("S3 upload interrupted", ex);
        }
    }

    private static byte[] getSignatureKey(String key, String dateStamp, String region, String service) {
        byte[] kSecret = ("AWS4" + key).getBytes(StandardCharsets.UTF_8);
        byte[] kDate = hmacSha256(kSecret, dateStamp);
        byte[] kRegion = hmacSha256(kDate, region);
        byte[] kService = hmacSha256(kRegion, service);
        return hmacSha256(kService, "aws4_request");
    }

    private static byte[] hmacSha256(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 error", ex);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 error", ex);
        }
    }
}
