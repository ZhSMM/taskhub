package com.example.taskhub.modules.toolkit.excel;

import com.alibaba.excel.EasyExcel;
import com.example.taskhub.modules.toolkit.mybatisplus.entity.DemoProduct;
import com.example.taskhub.modules.toolkit.mybatisplus.service.DemoProductService;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.util.List;

/**
 * Excel 导出服务（EasyExcel）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的 Excel 层。
 */
@Service
public class ExcelExportService {

    private final DemoProductService productService;

    public ExcelExportService(DemoProductService productService) {
        this.productService = productService;
    }

    /**
     * 把商品列表导出成 Excel，写到输出流。
     *
     * <p>输出流由 Controller 拿到（HTTP 响应流），这样 Service 就不用认识 HTTP。
     */
    public void exportProducts(OutputStream out) {
        List<DemoProductExcel> rows = productService.listAll().stream()
                .map(this::toExcelRow)
                .toList();

        EasyExcel.write(out, DemoProductExcel.class)
                .sheet("商品列表")
                .doWrite(rows);
    }

    /** 实体 → Excel 行对象。 */
    private DemoProductExcel toExcelRow(DemoProduct product) {
        DemoProductExcel row = new DemoProductExcel();
        row.setId(product.getId());
        row.setName(product.getName());
        row.setCategory(product.getCategory());
        row.setPrice(product.getPrice() == null ? null : product.getPrice().toPlainString());
        row.setStock(product.getStock());
        return row;
    }
}
