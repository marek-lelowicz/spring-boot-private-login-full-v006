package com.example.privatelogin.mapper;


import com.example.privatelogin.domain.AppUser;
import com.example.privatelogin.dto.AppUserCreateDto;
import com.example.privatelogin.dto.AppUserUpdateDto;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface AppUserMapper {
    AppUser toEntity(AppUserCreateDto dto);
    AppUserUpdateDto toUpdateDto(AppUser entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(AppUserUpdateDto dto, @MappingTarget AppUser entity);
}
