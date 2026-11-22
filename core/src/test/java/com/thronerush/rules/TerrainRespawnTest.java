package com.thronerush.rules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import com.thronerush.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifications des ressources réelles : surfaces et trous des trois maps, planches de mort des deux couleurs. */
class TerrainRespawnTest {
    /** @return dossier des ressources, depuis le répertoire Gradle core ou la racine du dépôt. */
    private Path assets() {
        return Files.isDirectory(Path.of("assets")) ? Path.of("assets") : Path.of("..", "assets");
    }

    /**
     * Lit les seules boîtes d'objets utiles, sans charger les textures via OpenGL.
     * @param document carte XML
     * @param layer nom du calque
     * @param name nom d'objet
     * @return rectangles avec l'axe Y converti comme dans TmxMapLoader
     */
    private List<Box> boxes(Document document, String layer, String name) {
        List<Box> result = new ArrayList<>();
        Element map = document.getDocumentElement();
        float height = Float.parseFloat(map.getAttribute("height"))
                * Float.parseFloat(map.getAttribute("tileheight"));
        NodeList groups = document.getElementsByTagName("objectgroup");
        for (int index = 0; index < groups.getLength(); index++) {
            Element group = (Element) groups.item(index);
            if (!layer.equals(group.getAttribute("name"))) continue;
            NodeList objects = group.getElementsByTagName("object");
            for (int item = 0; item < objects.getLength(); item++) {
                Element object = (Element) objects.item(item);
                if (!name.equals(object.getAttribute("name"))) continue;
                float h = Float.parseFloat(object.getAttribute("height"));
                result.add(new Box(Float.parseFloat(object.getAttribute("x")),
                        height - Float.parseFloat(object.getAttribute("y")) - h,
                        Float.parseFloat(object.getAttribute("width")), h));
            }
        }
        return result;
    }

    /**
     * Sur chaque map, le placement trouve un support sur chacun des sept écrans, pour les deux
     * directions d'objectif, sans jamais poser le réapparu dans un trou mortel.
     */
    @ParameterizedTest
    @ValueSource(strings = {"castle", "crypte", "donjon"})
    void realMapsAllowSafeRespawnsOnEveryScreen(String map) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(assets().resolve("maps/" + map + ".tmx").toFile());
        List<Box> solids = boxes(document, "collisions", "solide");
        List<Box> hazards = boxes(document, "zones", "mort");
        assertFalse(solids.isEmpty());
        assertFalse(hazards.isEmpty(), "chaque niveau a des trous mortels");
        for (int screen = -3; screen <= 3; screen++) {
            for (PlayerId killer : PlayerId.values()) {
                float center = Match.screenCenterX(screen);
                Match match = new Match(killer);
                match.followPriority(center);
                Fighter a = Fighters.knight(center, 48f, 48f);
                Fighter b = Fighters.knight(center + 30f, 48f, 48f, false);
                DeathRules deaths = new DeathRules(match, a, b, solids, hazards, new RespawnPolicy(48f));
                deaths.handleCombat(new CombatResult(CombatResult.Type.HIT, killer,
                        killer.opponent(), AttackHeight.MID, AttackHeight.MID));
                deaths.update(1f);
                Fighter returning = killer == PlayerId.P1 ? b : a;
                assertFalse(returning.isDead(), map + " écran=" + screen + " prioritaire=" + killer);
                assertEquals(screen, Match.screenIndexAt(returning.getX()));
                for (Box solid : solids) assertFalse(returning.getHurtbox().overlaps(solid));
                for (Box hazard : hazards) assertFalse(returning.getHurtbox().overlaps(hazard));
            }
        }
    }

    /** Les deux planches utilisées par le renderer sont découpables en cellules de chevalier 120x80. */
    @Test void deathSheetsExistForBothPlayers() throws Exception {
        for (String colour : new String[]{"colour1", "colour2"}) {
            var sheet = ImageIO.read(assets().resolve("characters/knight/" + colour
                    + "/_DeathNoMovement.png").toFile());
            assertNotNull(sheet); assertEquals(80, sheet.getHeight());
            assertEquals(0, sheet.getWidth() % 120); assertTrue(sheet.getWidth() > 120);
        }
    }
}
