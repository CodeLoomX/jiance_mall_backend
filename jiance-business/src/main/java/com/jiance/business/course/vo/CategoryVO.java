package com.jiance.business.course.vo;

public record CategoryVO(String code, String name, String iconUrl, Integer sortOrder,
                         String status, Integer shortcut, Long courseCount)
{
}
