package com.example.shiguang.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页结果封装，将 MyBatis-Plus 的 IPage 转换为前端易消费的结构。
 */
@Data
public class PageResult<T> {

    /** 当前页数据列表 */
    private List<T> list;
    /** 总记录数 */
    private Long total;
    /** 当前页码 */
    private Long pageNum;
    /** 每页大小 */
    private Long pageSize;
    /** 总页数 */
    private Long pages;

    /**
     * 前端契约别名：前端统一按 records 读取当前页数据，
     * 序列化时会与 list 同步输出，保证新旧调用方都兼容。
     */
    public List<T> getRecords() {
        return list;
    }

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> result = new PageResult<>();
        result.setList(page.getRecords());
        result.setTotal(page.getTotal());
        result.setPageNum(page.getCurrent());
        result.setPageSize(page.getSize());
        result.setPages(page.getPages());
        return result;
    }

    /**
     * 将分页实体列表映射为 VO 列表后再封装，避免在 Controller 里手写转换。
     */
    public static <E, T> PageResult<T> of(IPage<E> page, Function<E, T> mapper) {
        PageResult<T> result = new PageResult<>();
        result.setList(page.getRecords().stream().map(mapper).toList());
        result.setTotal(page.getTotal());
        result.setPageNum(page.getCurrent());
        result.setPageSize(page.getSize());
        result.setPages(page.getPages());
        return result;
    }
}