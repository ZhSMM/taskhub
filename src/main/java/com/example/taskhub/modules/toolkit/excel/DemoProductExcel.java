package com.example.taskhub.modules.toolkit.excel;

import com.alibaba.excel.annotation.ExcelProperty;

/**
 * Excel 导出的行模型（EasyExcel）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的 Excel 层。
 *
 * <p><b>EasyExcel 的思路：</b>定义一个「和 Excel 列一一对应」的普通类，
 * 用 {@code @ExcelProperty("列名")} 标注每个字段，
 * 然后 {@code EasyExcel.write(...).doWrite(list)} 就能导出一个文件。
 *
 * <p>比原生 POI 简单在哪？POI 要手动建 Sheet、设样式、循环写行；
 * EasyExcel 这些都自动完成，而且内存占用低（大数据量也不会 OOM）。
 *
 * <p><b>注意：</b>这个类和数据库实体是分开的——
 * 导出格式和存储结构是两回事，耦合了以后改一个就会连累另一个。
 */
public class DemoProductExcel {

    @ExcelProperty("商品ID")
    private Long id;

    @ExcelProperty("商品名称")
    private String name;

    @ExcelProperty("分类")
    private String category;

    @ExcelProperty("价格")
    private String price;

    @ExcelProperty("库存")
    private Integer stock;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPrice() {
        return price;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
