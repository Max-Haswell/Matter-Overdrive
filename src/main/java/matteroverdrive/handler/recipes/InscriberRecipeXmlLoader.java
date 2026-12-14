package matteroverdrive.handler.recipes;

import matteroverdrive.Reference;
import matteroverdrive.data.recipes.InscriberRecipe;
import matteroverdrive.util.MOLog;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.apache.logging.log4j.Level;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Loads CE-style Inscriber XML recipes while registering through the 1.7.10 API. */
public final class InscriberRecipeXmlLoader {
    private static final String DEFAULT_RESOURCE = "/assets/mo/recipes/inscriber.xml";

    private InscriberRecipeXmlLoader() {
    }

    /**
     * Creates the user-editable XML file from the packaged defaults on first run,
     * then registers its recipes. A malformed file is all-or-nothing and returns
     * false so the caller can retain the built-in legacy recipes.
     */
    public static boolean loadConfiguredRecipes(File configFile) {
        if (configFile == null) {
            MOLog.warn("Inscriber recipe config path is missing; using built-in recipes.");
            return false;
        }
        if (!configFile.isFile() && !copyDefaultResource(configFile)) {
            return false;
        }

        try (InputStream input = new FileInputStream(configFile)) {
            List<InscriberRecipe> recipes = parse(new InputSource(new InputStreamReader(input, StandardCharsets.UTF_8)));
            register(recipes);
            MOLog.info("Loaded %s Inscriber recipes from %s", recipes.size(), configFile.getAbsolutePath());
            return true;
        } catch (Exception exception) {
            MOLog.log(Level.ERROR, exception,
                    "Could not load Inscriber recipes from %s; using built-in recipes.", configFile.getAbsolutePath());
            return false;
        }
    }

    /** Registers every recipe in a CE-style XML IMC string, preserving legacy NBT IMC separately. */
    public static int registerFromXml(String xml) throws Exception {
        if (xml == null || xml.trim().isEmpty()) {
            throw new IllegalArgumentException("Inscriber recipe XML message is empty.");
        }
        List<InscriberRecipe> recipes = parse(new InputSource(new StringReader(xml)));
        register(recipes);
        return recipes.size();
    }

    private static boolean copyDefaultResource(File target) {
        if (target.exists()) {
            MOLog.warn("Inscriber recipe path is not a regular file: %s", target.getAbsolutePath());
            return false;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
            MOLog.warn("Could not create Inscriber recipe directory: %s", parent.getAbsolutePath());
            return false;
        }

        try (InputStream input = InscriberRecipeXmlLoader.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (input == null) {
                MOLog.warn("Packaged Inscriber recipe defaults are missing at %s", DEFAULT_RESOURCE);
                return false;
            }
            try (OutputStream output = new FileOutputStream(target)) {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = input.read(buffer)) != -1) {
                    output.write(buffer, 0, length);
                }
            }
            return true;
        } catch (Exception exception) {
            MOLog.log(Level.ERROR, exception,
                    "Could not create Inscriber recipe config at %s", target.getAbsolutePath());
            return false;
        }
    }

    private static List<InscriberRecipe> parse(InputSource source) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(source);
        Element root = document.getDocumentElement();
        if (root == null) {
            throw new IllegalArgumentException("Inscriber recipe XML has no document element.");
        }

        NodeList recipeNodes = document.getElementsByTagName("recipe");
        if (recipeNodes.getLength() == 0 && !"recipes".equals(root.getTagName())) {
            throw new IllegalArgumentException("Inscriber recipe XML must contain <recipe> entries.");
        }

        List<InscriberRecipe> recipes = new ArrayList<InscriberRecipe>();
        for (int i = 0; i < recipeNodes.getLength(); i++) {
            Node node = recipeNodes.item(i);
            if (node instanceof Element) {
                recipes.add(parseRecipe((Element) node));
            }
        }
        return recipes;
    }

    private static InscriberRecipe parseRecipe(Element element) {
        int energy = requiredInt(element, "energy");
        int time = requiredInt(element, "time");
        if (energy <= 0 || time <= 0) {
            throw new IllegalArgumentException("Inscriber recipe energy and time must be greater than zero.");
        }

        Element primary = null;
        Element secondary = null;
        Element output = null;
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (!(child instanceof Element)) {
                continue;
            }
            Element ingredient = (Element) child;
            if ("primary".equals(ingredient.getTagName())) {
                if (primary != null) {
                    throw new IllegalArgumentException("Inscriber recipe has more than one <primary> input.");
                }
                primary = ingredient;
            } else if ("secondary".equals(ingredient.getTagName())) {
                if (secondary != null) {
                    throw new IllegalArgumentException("Inscriber recipe has more than one <secondary> input.");
                }
                secondary = ingredient;
            } else if ("output".equals(ingredient.getTagName())) {
                if (output != null) {
                    throw new IllegalArgumentException("Inscriber recipe has more than one <output>.");
                }
                output = ingredient;
            }
        }
        if (primary == null || secondary == null || output == null) {
            throw new IllegalArgumentException("Every Inscriber recipe requires primary, secondary, and output stacks.");
        }

        return new InscriberRecipe(parseStack(primary), parseStack(secondary), parseStack(output), energy, time);
    }

    private static ItemStack parseStack(Element element) {
        String modId = requiredAttribute(element, "modid");
        String itemName = requiredAttribute(element, "name");
        if ("matteroverdrive".equalsIgnoreCase(modId)) {
            // CE uses the modern namespace; the legacy registry ID is "mo".
            modId = Reference.MOD_ID;
        }
        int metadata = optionalInt(element, "meta", 0);
        int count = optionalInt(element, "count", 1);
        if (metadata < 0 || count <= 0) {
            throw new IllegalArgumentException("Inscriber item metadata must be non-negative and count must be positive.");
        }

        Item item = (Item) Item.itemRegistry.getObject(modId + ":" + itemName);
        if (item == null) {
            throw new IllegalArgumentException("Unknown Inscriber recipe item: " + modId + ":" + itemName);
        }
        return new ItemStack(item, count, metadata);
    }

    private static String requiredAttribute(Element element, String name) {
        String value = element.getAttribute(name);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing '" + name + "' on <" + element.getTagName() + ">.");
        }
        return value.trim();
    }

    private static int requiredInt(Element element, String name) {
        String value = requiredAttribute(element, name);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid integer '" + name + "' on <" + element.getTagName() + ">.", exception);
        }
    }

    private static int optionalInt(Element element, String name, int defaultValue) {
        if (!element.hasAttribute(name) || element.getAttribute(name).trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(element.getAttribute(name).trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid integer '" + name + "' on <" + element.getTagName() + ">.", exception);
        }
    }

    private static void register(List<InscriberRecipe> recipes) {
        for (InscriberRecipe recipe : recipes) {
            InscriberRecipes.registerRecipe(recipe);
        }
    }
}
