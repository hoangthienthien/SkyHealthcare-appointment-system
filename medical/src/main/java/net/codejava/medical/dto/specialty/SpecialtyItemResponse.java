package net.codejava.medical.dto.specialty;

public record SpecialtyItemResponse(
        Long id,
        String code,
        String name,
        String description
) {
}
