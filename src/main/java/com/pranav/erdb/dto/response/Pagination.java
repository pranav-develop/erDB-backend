package com.pranav.erdb.dto.response;

import lombok.*;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Pagination {
    private Integer size;
    private Integer page;
    private Integer total;
}
