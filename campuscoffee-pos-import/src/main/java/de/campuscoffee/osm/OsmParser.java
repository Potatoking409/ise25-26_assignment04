package de.campuscoffee.osm;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class OsmParser {

    public List<Pos> parseOsmFile(String filePath) {
        List<Pos> posList = new ArrayList<>();
        try {
            File inputFile = new File(filePath);
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();

            NodeList nodeList = doc.getElementsByTagName("node");
            for (int i = 0; i < nodeList.getLength(); i++) {
                Element element = (Element) nodeList.item(i);
                String id = element.getAttribute("id");
                String name = element.getElementsByTagName("tag").item(0).getAttributes().getNamedItem("v").getNodeValue();
                String lat = element.getAttribute("lat");
                String lon = element.getAttribute("lon");

                Pos pos = new Pos();
                pos.setId(id);
                pos.setName(name);
                pos.setLocation(new Location(Double.parseDouble(lat), Double.parseDouble(lon)));
                posList.add(pos);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return posList;
    }
}