package com.funagent.dto.result.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 分页数据列表，序列化为 items */
    @JsonProperty("items")
    private List<T> content;

    /** 当前页码，从 1 开始，序列化为 pageNumber */
    @JsonProperty("pageNumber")
    private int number;

    /** 每页条数，序列化为 pageSize */
    @JsonProperty("pageSize")
    private int size;

    /** 总条数，序列化为 total */
    @JsonProperty("total")
    private long totalElements;

    public <S> PageResult<T> convertFrom(Page<S> source, Function<S, T> mapper) {
        setContent(source.getContent().stream().map(mapper).collect(Collectors.toList()));
        setSize(source.getSize());
        setNumber(source.getNumber() + 1);
        setTotalElements(source.getTotalElements());
        return this;
    }

    public static <T> PageResult<T> empty(int pageNumber, int pageSize) {
        return PageResult.<T>builder()
                .content(new ArrayList<>())
                .number(pageNumber)
                .size(pageSize)
                .totalElements(0)
                .build();
    }

    public static <T> PageResult<T> of(List<T> content, int pageNumber, int pageSize, long total) {
        return PageResult.<T>builder()
                .content(content)
                .number(pageNumber)
                .size(pageSize)
                .totalElements(total)
                .build();
    }
}
