import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import de.campuscoffee.service.PosImportService;
import de.campuscoffee.repository.PosRepository;
import de.campuscoffee.model.Pos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

class PosImportServiceTest {

    @InjectMocks
    private PosImportService posImportService;

    @Mock
    private PosRepository posRepository;

    private Pos pos;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        pos = new Pos();
        pos.setId(1L);
        pos.setName("Rada Coffee & Rösterei");
        pos.setLocation("Altstadt");
    }

    @Test
    void testSavePos() {
        when(posRepository.save(any(Pos.class))).thenReturn(pos);

        Pos savedPos = posImportService.savePos(pos);

        assertNotNull(savedPos);
        assertEquals("Rada Coffee & Rösterei", savedPos.getName());
        verify(posRepository, times(1)).save(pos);
    }

    @Test
    void testFindPosById() {
        when(posRepository.findById(1L)).thenReturn(Optional.of(pos));

        Optional<Pos> foundPos = posImportService.findPosById(1L);

        assertTrue(foundPos.isPresent());
        assertEquals("Rada Coffee & Rösterei", foundPos.get().getName());
        verify(posRepository, times(1)).findById(1L);
    }

    @Test
    void testDeletePos() {
        doNothing().when(posRepository).deleteById(1L);

        posImportService.deletePos(1L);

        verify(posRepository, times(1)).deleteById(1L);
    }
}