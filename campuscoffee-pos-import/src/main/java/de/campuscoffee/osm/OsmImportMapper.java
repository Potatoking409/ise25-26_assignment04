package de.campuscoffee.osm;

import de.campuscoffee.model.Pos;
import de.campuscoffee.dto.PosDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OsmImportMapper {

    @Mapping(source = "name", target = "name")
    @Mapping(source = "location", target = "location")
    PosDto toDto(Pos pos);

    @Mapping(source = "name", target = "name")
    @Mapping(source = "location", target = "location")
    Pos toEntity(PosDto posDto);
}