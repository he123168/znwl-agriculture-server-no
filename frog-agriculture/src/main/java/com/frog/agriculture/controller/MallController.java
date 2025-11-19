package com.frog.agriculture.controller;

import com.frog.common.core.controller.BaseController;
import com.frog.common.core.domain.AjaxResult;
import com.frog.agriculture.domain.TraceSellpro;
import com.frog.agriculture.service.ITraceSellproService;
import com.frog.common.config.RuoYiConfig;
import com.frog.common.constant.Constants;
import com.frog.common.utils.file.FileUploadUtils;
import com.frog.framework.config.ServerConfig;
import com.github.pagehelper.PageInfo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 线上商城 - 商品列表
 */
@RestController
@RequestMapping("/mall/product")
public class MallController extends BaseController {

    @Autowired
    private ITraceSellproService traceSellproService;

    @Autowired
    private ServerConfig serverConfig;

    /**
     * 商品分页列表（复用溯源产品数据）
     */
    @GetMapping("/list")
    public AjaxResult list(TraceSellpro query,
                           @RequestParam(value = "keyword", required = false) String keyword,
                           @RequestParam(value = "category", required = false) String category,
                           @RequestParam(value = "minPrice", required = false) Double minPrice,
                           @RequestParam(value = "maxPrice", required = false) Double maxPrice,
                           @RequestParam(value = "order", required = false) String order) {
        startPage();
        List<TraceSellpro> list = traceSellproService.selectTraceSellproList(query);
        // 处理图片路径，确保格式正确
        list.forEach(this::normalizeImagePath);
        
        // 简单过滤：关键字匹配名称/规格/产地；分类以产地充当；价格区间
        List<TraceSellpro> filtered = list.stream().filter(p -> {
            boolean ok = true;
            if (StringUtils.isNotBlank(keyword)) {
                String k = keyword.toLowerCase();
                ok = (StringUtils.containsIgnoreCase(p.getSellproName(), k)
                        || StringUtils.containsIgnoreCase(p.getSellproGuige(), k)
                        || StringUtils.containsIgnoreCase(p.getSellproArea(), k));
            }
            if (ok && StringUtils.isNotBlank(category)) {
                ok = StringUtils.equals(category, defaultCategory(p));
            }
            if (ok && (minPrice != null || maxPrice != null)) {
                Double price = null;
                try { price = (Double) p.getClass().getMethod("getPrice").invoke(p); } catch (Exception ignored) {}
                if (minPrice != null && (price == null || price < minPrice)) ok = false;
                if (maxPrice != null && (price == null || price > maxPrice)) ok = false;
            }
            return ok;
        }).collect(Collectors.toList());

        // 排序
        if (StringUtils.isNotBlank(order)) {
            switch (order) {
                case "priceAsc":
                    filtered.sort(Comparator.comparing(o -> safePrice(o)));
                    break;
                case "priceDesc":
                    filtered.sort(Comparator.comparing((TraceSellpro o) -> safePrice(o)).reversed());
                    break;
                case "name":
                    filtered.sort(Comparator.comparing(TraceSellpro::getSellproName, Comparator.nullsLast(String::compareTo)));
                    break;
                default:
            }
        }

        // 类目
        List<Map<String, String>> categories = list.stream()
                .map(this::defaultCategory)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .map(c -> {
                    Map<String, String> m = new HashMap<>();
                    m.put("label", c);
                    m.put("value", c);
                    return m;
                }).collect(Collectors.toList());

        Map<String, Object> payload = new HashMap<>();
        payload.put("rows", filtered);
        payload.put("total", new PageInfo<>(list).getTotal());
        payload.put("categories", categories);
        return AjaxResult.success(payload);
    }

    /** 商品详情 */
    @GetMapping("/detail")
    public AjaxResult detail(@RequestParam("id") Long id) {
        TraceSellpro p = traceSellproService.selectTraceSellproBySellproId(id);
        if (p != null) {
            normalizeImagePath(p);
        }
        return AjaxResult.success(p);
    }

    /** 简单推荐：返回前 N 条 */
    @GetMapping("/recommend")
    public AjaxResult recommend(@RequestParam(value = "limit", required = false, defaultValue = "8") Integer limit) {
        List<TraceSellpro> all = traceSellproService.selectTraceSellproList(new TraceSellpro());
        // 处理图片路径，确保格式正确
        all.forEach(this::normalizeImagePath);
        List<TraceSellpro> rows = all.stream().limit(limit).collect(Collectors.toList());
        Map<String, Object> data = new HashMap<>();
        data.put("rows", rows);
        return AjaxResult.success(data);
    }

    /**
     * 商城图片上传接口
     * 上传到 mall 目录下
     */
    @PostMapping("/upload")
    public AjaxResult uploadImage(MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return AjaxResult.error("上传文件不能为空");
            }
            // 商城图片存储路径：{profile}/mall/
            // 确保路径分隔符正确
            String profile = RuoYiConfig.getProfile();
            String mallPath = profile.endsWith("/") || profile.endsWith("\\") 
                    ? profile + "mall" 
                    : profile + "/mall";
            // 上传并返回新文件名称（格式：/profile/mall/日期/UUID.扩展名）
            String fileName = FileUploadUtils.upload(mallPath, file);
            String url = serverConfig.getUrl() + fileName;
            AjaxResult ajax = AjaxResult.success();
            ajax.put("fileName", fileName);
            ajax.put("url", url);
            return ajax;
        } catch (Exception e) {
            return AjaxResult.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 规范化图片路径，确保商城图片路径格式为 /profile/mall/...
     * 如果图片路径为空或已经是正确格式，则不处理
     * 如果图片路径是相对路径或其他格式，转换为标准格式
     */
    private void normalizeImagePath(TraceSellpro product) {
        if (product == null) {
            return;
        }
        String imgPath = product.getSellproImg();
        if (StringUtils.isBlank(imgPath)) {
            return;
        }
        
        // 如果已经是 /profile/mall 开头的路径，直接返回
        if (imgPath.startsWith(Constants.RESOURCE_PREFIX + "/mall")) {
            return;
        }
        
        // 如果已经是 /profile 开头但不是 mall 目录，转换为 mall 目录
        if (imgPath.startsWith(Constants.RESOURCE_PREFIX)) {
            // 提取相对路径部分（去掉 /profile 前缀）
            String relativePath = imgPath.substring(Constants.RESOURCE_PREFIX.length());
            // 移除开头的斜杠
            if (relativePath.startsWith("/")) {
                relativePath = relativePath.substring(1);
            }
            // 如果路径中包含 upload/ 或其他目录，保留日期路径结构
            // 例如：/profile/upload/2023/08/02/xxx.png -> /profile/mall/2023/08/02/xxx.png
            if (relativePath.startsWith("upload/")) {
                // 保留 upload/ 后面的路径（包括日期路径）
                String pathAfterUpload = relativePath.substring("upload/".length());
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + pathAfterUpload);
            } else {
                // 如果没有 upload/ 前缀，提取文件名
                String fileName = relativePath.contains("/") 
                        ? relativePath.substring(relativePath.lastIndexOf("/") + 1)
                        : relativePath;
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + fileName);
            }
            return;
        }
        
        // 如果是绝对路径（Windows路径或Linux路径），转换为相对路径
        if (imgPath.contains(":\\") || (imgPath.startsWith("/") && !imgPath.startsWith(Constants.RESOURCE_PREFIX))) {
            // 检查是否包含 mall 目录
            String mallDir = "mall";
            int mallIndex = imgPath.indexOf(mallDir);
            if (mallIndex >= 0) {
                // 提取 mall/ 后面的路径（包括日期路径）
                String pathAfterMall = imgPath.substring(mallIndex + mallDir.length());
                // 将反斜杠转换为正斜杠
                pathAfterMall = pathAfterMall.replace("\\", "/");
                // 移除开头的斜杠
                if (pathAfterMall.startsWith("/")) {
                    pathAfterMall = pathAfterMall.substring(1);
                }
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + pathAfterMall);
            } else {
                // 如果找不到 mall 目录，提取文件名
                String fileName = imgPath.contains("\\") 
                        ? imgPath.substring(imgPath.lastIndexOf("\\") + 1)
                        : imgPath.substring(imgPath.lastIndexOf("/") + 1);
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + fileName);
            }
        } else {
            // 如果是相对路径，确保以 /profile/mall 开头
            if (!imgPath.startsWith("/")) {
                imgPath = "/" + imgPath;
            }
            // 如果路径中包含 mall/，保留后面的路径
            if (imgPath.contains("mall/")) {
                String pathAfterMall = imgPath.substring(imgPath.indexOf("mall/") + "mall/".length());
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + pathAfterMall);
            } else {
                // 否则只提取文件名
                String fileName = imgPath.contains("/") 
                        ? imgPath.substring(imgPath.lastIndexOf("/") + 1)
                        : imgPath;
                product.setSellproImg(Constants.RESOURCE_PREFIX + "/mall/" + fileName);
            }
        }
    }

    private String defaultCategory(TraceSellpro p) {
        return StringUtils.defaultString(p.getSellproArea(), "其它");
    }

    private Double safePrice(TraceSellpro p) {
        try { Object v = p.getClass().getMethod("getPrice").invoke(p); return v==null?0.0:((Number)v).doubleValue(); } catch (Exception e) { return 0.0; }
    }
} 