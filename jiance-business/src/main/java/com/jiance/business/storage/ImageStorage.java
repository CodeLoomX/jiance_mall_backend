package com.jiance.business.storage;

import com.jiance.common.config.JianceConfig;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.file.FileUploadUtils;
import com.jiance.common.utils.file.MimeTypeUtils;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageStorage {
    private static final Logger log = LoggerFactory.getLogger(ImageStorage.class);
    private static final Map<String,String> TYPES = Map.of("png","image/png","jpg","image/jpeg","jpeg","image/jpeg",
        "gif","image/gif","bmp","image/bmp");
    private static final String NAME = "[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}";
    private static final Pattern FILENAME = Pattern.compile(NAME + "\\.(?:png|jpe?g|bmp|gif)");
    private static final Pattern MEMBER_AVATAR = Pattern.compile("/profile/(?:eos/)?avatar/" + NAME + "\\.png");
    private final MinioClient client;
    private final String bucket;

    public ImageStorage(Environment env) {
        if (!env.getProperty("jiance.eos.enabled",Boolean.class,false)) {
            this.client = null;
            this.bucket = null;
            return;
        }
        this.bucket = setting(env,"bucket");
        this.client = MinioClient.builder().endpoint(setting(env,"endpoint")).region(setting(env,"region"))
            .credentials(setting(env,"access-key"),setting(env,"secret-key")).build();
        if (env.getProperty("jiance.eos.virtual-host",Boolean.class,false)) client.enableVirtualStyleEndpoint();
        else client.disableVirtualStyleEndpoint();
        client.setTimeout(5000, 30000, 30000);
    }

    private static String setting(Environment env, String key) {
        var value = env.getProperty("jiance.eos." + key);
        if (value == null || value.isBlank()) throw new IllegalStateException("启用 EOS 需配置 jiance.eos." + key);
        return value.strip();
    }

    @PreDestroy
    public void close() throws Exception {
        if (client!=null) client.close();
    }

    public static boolean isMemberAvatar(String url) {
        return MEMBER_AVATAR.matcher(url).matches();
    }

    static boolean isImage(MultipartFile file) {
        return TYPES.containsKey(FileUploadUtils.getExtension(file).toLowerCase(Locale.ROOT));
    }

    // 仅由图库在登记失败时，清理刚生成的文件。
    void discardUpload(String url) {
        try {
            if (client == null) Files.deleteIfExists(Path.of(JianceConfig.getProfile(),url.substring("/profile/".length())));
            else client.removeObject(io.minio.RemoveObjectArgs.builder().bucket(bucket)
                .object(url.substring("/profile/eos/".length())).build());
        } catch (Exception e) {
            log.warn("图库登记失败后无法清理文件 {}",url,e);
        }
    }

    public String upload(MultipartFile file, boolean avatar) throws Exception {
        String ext = FileUploadUtils.getExtension(file).toLowerCase(Locale.ROOT);
        if (!avatar && !isImage(file)) return FileUploadUtils.upload(JianceConfig.getUploadPath(),file);
        FileUploadUtils.assertAllowed(file, MimeTypeUtils.IMAGE_EXTENSION);
        validateImage(file, ext);
        if (client == null) {
            String dir = avatar ? JianceConfig.getAvatarPath() : JianceConfig.getUploadPath();
            return FileUploadUtils.upload(dir,file,MimeTypeUtils.IMAGE_EXTENSION,true);
        }
        String key = (avatar ? "avatar/" : "upload/") + UUID.randomUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            return put(key,ext,in,file.getSize());
        }
    }

    private static void validateImage(MultipartFile file, String extension) throws IOException {
        try (var source = file.getInputStream(); var input = ImageIO.createImageInputStream(source)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ServiceException("图片无法读取，请重新选择",400);
            var reader = readers.next();
            try {
                reader.setInput(input,true,true);
                var actual = TYPES.get(reader.getFormatName().toLowerCase(Locale.ROOT));
                if (!TYPES.get(extension).equals(actual) || reader.getWidth(0)<1 || reader.getHeight(0)<1)
                    throw new ServiceException("图片内容与文件格式不符",400);
            } finally {
                reader.dispose();
            }
        }
    }

    public String memberAvatar(BufferedImage small) throws IOException {
        String key = "avatar/" + UUID.randomUUID() + ".png";
        if (client==null) {
            var path = Path.of(JianceConfig.getProfile(),key);
            Files.createDirectories(path.getParent());
            ImageIO.write(small, "png", path.toFile());
            return "/profile/" + key;
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(small,"png",bytes);
        return put(key,"png",new ByteArrayInputStream(bytes.toByteArray()),bytes.size());
    }

    private String put(String key, String ext, InputStream data, long length) {
        try {
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key).contentType(TYPES.get(ext))
                .stream(data,length,-1).build());
            return "/profile/eos/" + key;
        } catch (Exception e) {
            log.warn("EOS upload failed for {} ({})",key,e.getClass().getSimpleName());
            throw new ServiceException("图片存储暂不可用，请稍后重试",503);
        }
    }

    public void serve(String folder, String name, HttpServletResponse response) throws IOException {
        if (client==null || !FILENAME.matcher(name).matches() || !("avatar".equals(folder) || "upload".equals(folder))) {
            response.setStatus(404);
            return;
        }
        String key=folder + "/" + name;
        try (var object=client.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build())) {
            response.setHeader("X-Content-Type-Options","nosniff");
            response.setHeader("Cache-Control","public, max-age=86400");
            response.setContentType(TYPES.get(name.substring(name.lastIndexOf('.')+1)));
            object.transferTo(response.getOutputStream());
        } catch (Exception e) {
            if (response.isCommitted()) throw new IOException("图片传输中断",e);
            response.resetBuffer();
            if (e instanceof ErrorResponseException error && "NoSuchKey".equals(error.errorResponse().code())) {
                response.setStatus(404);
            } else {
                log.warn("EOS read failed for {} ({})",key,e.getClass().getSimpleName());
                response.setStatus(503);
            }
        }
    }
}
