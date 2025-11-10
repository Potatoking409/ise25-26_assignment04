package de.seuhd.campuscoffee.data.impl;

import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OsmDataServiceImplTest {

    @SuppressWarnings("unchecked")
    @Test
    void fetchNode_parsesXmlResponseToDomainModel() throws IOException, InterruptedException {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                <osm version=\"0.6\" generator=\"OpenStreetMap server\">
                  <node id=\"5589879349\" lat=\"49.41319\" lon=\"8.70987\">
                    <tag k=\"amenity\" v=\"cafe\"/>
                    <tag k=\"name\" v=\"Rada Coffee &amp; Rösterei\"/>
                    <tag k=\"addr:street\" v=\"Untere Straße\"/>
                    <tag k=\"addr:housenumber\" v=\"21\"/>
                    <tag k=\"addr:postcode\" v=\"69117\"/>
                    <tag k=\"addr:city\" v=\"Heidelberg\"/>
                  </node>
                </osm>
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        OsmDataServiceImpl service = new OsmDataServiceImpl(httpClient);
        OsmNode osmNode = service.fetchNode(5589879349L);

        assertThat(osmNode.nodeId()).isEqualTo(5589879349L);
        assertThat(osmNode.latitude()).isEqualTo(49.41319);
        assertThat(osmNode.longitude()).isEqualTo(8.70987);
        assertThat(osmNode.tags())
                .containsEntry("amenity", "cafe")
                .containsEntry("name", "Rada Coffee & Rösterei")
                .containsEntry("addr:street", "Untere Straße")
                .containsEntry("addr:housenumber", "21")
                .containsEntry("addr:postcode", "69117")
                .containsEntry("addr:city", "Heidelberg");
    }

    @SuppressWarnings("unchecked")
    @Test
    void fetchNode_http404ThrowsNotFound() throws IOException, InterruptedException {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(404);
        when(response.body()).thenReturn("""
                <osm version=\"0.6\" generator=\"OpenStreetMap server\"/>
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        OsmDataServiceImpl service = new OsmDataServiceImpl(httpClient);

        assertThatThrownBy(() -> service.fetchNode(1L))
                .isInstanceOf(OsmNodeNotFoundException.class);
    }
}
