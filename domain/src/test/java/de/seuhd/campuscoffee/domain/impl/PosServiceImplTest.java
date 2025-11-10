package de.seuhd.campuscoffee.domain.impl;

import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.model.Pos;
import de.seuhd.campuscoffee.domain.model.PosType;
import de.seuhd.campuscoffee.domain.ports.OsmDataService;
import de.seuhd.campuscoffee.domain.ports.PosDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PosServiceImplTest {

    @Mock
    private PosDataService posDataService;

    @Mock
    private OsmDataService osmDataService;

    private PosServiceImpl posService;

    @BeforeEach
    void setUp() {
        posService = new PosServiceImpl(posDataService, osmDataService);
    }

    @Test
    void importFromOsmNode_mapsCafeWithAllDetails() {
        Long nodeId = 5589879349L;
        OsmNode osmNode = OsmNode.builder()
                .nodeId(nodeId)
                .tag("name", "Rada Coffee & Rösterei")
                .tag("amenity", "cafe")
                .tag("description", "Local roastery and café")
                .tag("addr:street", "Untere Straße")
                .tag("addr:housenumber", "21")
                .tag("addr:postcode", "69117")
                .tag("addr:city", "Heidelberg")
                .build();

        when(osmDataService.fetchNode(nodeId)).thenReturn(osmNode);
        when(posDataService.upsert(any(Pos.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Pos result = posService.importFromOsmNode(nodeId);

        ArgumentCaptor<Pos> captor = ArgumentCaptor.forClass(Pos.class);
        verify(posDataService).upsert(captor.capture());
        Pos persisted = captor.getValue();

        assertThat(persisted.name()).isEqualTo("Rada Coffee & Rösterei");
        assertThat(persisted.description()).isEqualTo("Local roastery and café");
        assertThat(persisted.type()).isEqualTo(PosType.CAFE);
        assertThat(persisted.campus()).isEqualTo(CampusType.ALTSTADT);
        assertThat(persisted.street()).isEqualTo("Untere Straße");
        assertThat(persisted.houseNumber()).isEqualTo("21");
        assertThat(persisted.postalCode()).isEqualTo(69117);
        assertThat(persisted.city()).isEqualTo("Heidelberg");

        assertThat(result).isEqualTo(persisted);
    }

    @Test
    void importFromOsmNode_missingHouseNumberThrows() {
        Long nodeId = 111L;
        OsmNode osmNode = OsmNode.builder()
                .nodeId(nodeId)
                .tag("name", "Test Café")
                .tag("amenity", "cafe")
                .tag("addr:street", "Hauptstraße")
                .tag("addr:postcode", "69117")
                .tag("addr:city", "Heidelberg")
                .build();

        when(osmDataService.fetchNode(nodeId)).thenReturn(osmNode);

        assertThatThrownBy(() -> posService.importFromOsmNode(nodeId))
                .isInstanceOf(OsmNodeMissingFieldsException.class)
                .hasMessageContaining("addr:housenumber");

        verify(posDataService, never()).upsert(any());
    }
}
