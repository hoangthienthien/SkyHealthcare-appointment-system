package net.codejava.medical.dto.slot;

import java.util.List;

public record TimeSlotPageResponse (
    List<TimeSlotItemResponse> items,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean hasNext
)
{

}
