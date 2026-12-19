package com.example.shiguang.service;

import com.example.shiguang.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import javax.imageio.ImageIO;

/**
 * 防白嫖水印服务：纯 JDK java.awt.Graphics2D + ImageIO 实现。
 * 读取高清原图 → 长边等比缩放至 ≤1200px → 斜向平铺半透明文字水印 → 输出 JPEG 到公开预览目录。
 */
@Slf4j
@Service
public class WatermarkService {

    private static final int MAX_EDGE = 1200;
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd");

    @Value("${app.storage.uploads-path}")
    private String uploadsPath;

    /**
     * 生成带水印的预览图。
     *
     * @param sourceFile 私有原图磁盘文件
     * @param orderNo    订单号（用于水印文案，便于溯源）
     * @return 预览图公开访问 URL（/uploads/previews/...）
     */
    public String generateWatermarkedPreview(File sourceFile, String orderNo) {
        try {
            BufferedImage src = ImageIO.read(sourceFile);
            if (src == null) {
                throw new BusinessException("无法读取图片内容，请上传有效的图片文件");
            }
            // 等比缩放，长边不超过 MAX_EDGE，降低选页网络流量
            int w = src.getWidth();
            int h = src.getHeight();
            double scale = Math.min(1.0, (double) MAX_EDGE / Math.max(w, h));
            int tw = Math.max(1, (int) (w * scale));
            int th = Math.max(1, (int) (h * scale));

            BufferedImage target = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = target.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(src, 0, 0, tw, th, null);

            // 半透明白色 + -30° 旋转，网格平铺水印文案
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.32f));
            g.setColor(Color.WHITE);
            int fontSize = Math.max(18, tw / 20);
            g.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            String text = "拾光约拍 预览样图 · " + orderNo;
            FontMetrics fm = g.getFontMetrics();
            int stepX = fm.stringWidth(text) + fontSize * 3;
            int stepY = fontSize * 5;

            AffineTransform oldTransform = g.getTransform();
            g.rotate(Math.toRadians(-30), tw / 2.0, th / 2.0);
            for (int y = -th; y < th * 2; y += stepY) {
                for (int x = -tw; x < tw * 2; x += stepX) {
                    g.drawString(text, x, y);
                }
            }
            g.setTransform(oldTransform);
            g.dispose();

            // 输出到公开预览目录 storage/uploads/previews/yyyy/MM/dd/
            LocalDate now = LocalDate.now();
            String datePath = now.format(YEAR) + "/" + now.format(MONTH) + "/" + now.format(DAY);
            String storedName = UUID.randomUUID().toString().replace("-", "") + "_" + System.currentTimeMillis() + ".jpg";
            Path dir = Paths.get(uploadsPath, "previews", now.format(YEAR), now.format(MONTH), now.format(DAY));
            Files.createDirectories(dir);
            Path out = dir.resolve(storedName);
            ImageIO.write(target, "jpg", out.toFile());

            return "/uploads/previews/" + datePath + "/" + storedName;
        } catch (IOException e) {
            log.error("生成水印预览图失败: {}", e.getMessage(), e);
            throw new BusinessException("生成预览图失败，请重试");
        }
    }
}