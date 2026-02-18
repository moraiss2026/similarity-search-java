/*
réalisé par Mohamed Raiss El Fenni
numéro d’étudiants: 300296996

*/


import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;

public class SimilaritySearch {
        public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Usage: java SimilaritySearch <query_image_file> <image_database_directory>");
            return;
        }

        String queryImageFile = "queryImages/"+args[0];
        String imageDatabaseDirectory = args[1];

        SimilaritySearch similaritySearch = new SimilaritySearch();
        similaritySearch.searchSimilarImages(queryImageFile, imageDatabaseDirectory, 5);
    }

    public void searchSimilarImages(String queryImageFile, String imageDatabaseDirectory, int k) {

        // calculate the histogram of the query image, and compare them
        // Return the names of the top K similar images
        ColorImage queryImage = new ColorImage(queryImageFile);
        queryImage.reduceColor(3);
        ColorHistogram queryHistogram = new ColorHistogram(queryImage.getDepth());//depth=3
        queryHistogram.setImage(queryImage);
        //System.out.println(queryHistogram.getHistogram().length);
        //System.out.println(Arrays.toString(queryHistogram.getHistogram()));///normalisation okk


        File databaseDir = new File(imageDatabaseDirectory);
        File[] imageFiles = databaseDir.listFiles();

        if (imageFiles == null) {
            System.out.println("Image database directory is empty or does not exist.");
            return;
        }

        //PriorityQueue<ImageDistance> pq = new PriorityQueue<>(Comparator.reverseOrder());
        PriorityQueue<ImageDistance> pq = new PriorityQueue<>(Comparator.comparingDouble(ImageDistance::getSimilarity));

        for (File imageFile : imageFiles) {
            if (imageFile.isFile() && imageFile.getName().endsWith(".txt") && !imageFile.getName().equals(queryImageFile)) {
                ColorHistogram databaseHistogram = new ColorHistogram(imageFile.getName());

                double similarity = queryHistogram.compare(databaseHistogram);

                pq.offer(new ImageDistance(imageFile.getName(), similarity));

                if (pq.size() > k) {
                    pq.poll(); // Keep the top k similarities in the priority queue
                }
            }
        }

        // Print the top k similar images
        System.out.println("Top " + k + " similar images to " + queryImageFile + ":");
        while (!pq.isEmpty()) {
            ImageDistance imageDistance = pq.poll();
            System.out.println(imageDistance.getFilename() + " - Similarity: " + imageDistance.getSimilarity());
        }
    }

    private static class ImageDistance implements Comparable<ImageDistance>{
        private String filename;
        private double similarity;

        public ImageDistance(String filename, double similarity) {
            this.filename = filename;
            this.similarity = similarity;
        }

        public String getFilename() {
            return filename;
        }

        public double getSimilarity() {
            return similarity;
        }

        @Override
        public int compareTo(ImageDistance other) {
            // Compare ImageDistances based on similarity
            return Double.compare(this.similarity, other.similarity);
        }
    }



}

class ColorImage {
    private int width;
    private int height;
    private int depth; // Number of bits per pixel
    private int[][][] pixels; // Representation of pixel values

    public ColorImage(String filename) {
        try {
            File file = new File(filename);
            BufferedImage image = ImageIO.read(file);

            width = image.getWidth();
            height = image.getHeight();
            depth = 8; // Assuming 8 bits per channel

            pixels = new int[width][height][3];
            /*Initialise un tableau tridimensionnel d'entiers pour stocker les valeurs des pixels.
            Chaque pixel est représenté par un tableau de trois entiers correspondant aux canaux Rouge, Vert et Bleu.
            Les valeurs extraites sont ensuite stockées dans le tableau pixels[i][j][0], pixels[i][j][1] et pixels[i][j][2].
*/
            for (int i = 0; i < width; i++) {
                for (int j = 0; j < height; j++) {
                    int rgb = image.getRGB(i, j);
                    pixels[i][j][0] = (rgb >> 16) & 0xFF; // Red channel
                    pixels[i][j][1] = (rgb >> 8) & 0xFF;  // Green channel
                    pixels[i][j][2] = rgb & 0xFF;         // Blue channel
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getDepth() {
        return depth;
    }

    public int[] getPixel(int i, int j) {
        return pixels[i][j];
    }

    public void reduceColor(int d) {
        int maxColorValue = (1 << d) - 1;

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                pixels[i][j][0] = (pixels[i][j][0] >> (8 - d)) & maxColorValue;
                pixels[i][j][1] = (pixels[i][j][1] >> (8 - d)) & maxColorValue;
                pixels[i][j][2] = (pixels[i][j][2] >> (8 - d)) & maxColorValue;
            }
        }

        depth = d;
    }
}

class ColorHistogram {
    private int d; // Number of bits for color representation
    private double[] histogram; // Normalized histogram values

    public ColorHistogram(int d) {
        this.d = d;
        int numColors = (int) Math.pow(2, 3 * d);
        histogram = new double[numColors];
    }

    public ColorHistogram(String filename) {
        try {
            BufferedReader reader = new BufferedReader(new FileReader("imageDataset2_15_20/"+filename));

            // Lecture de la première ligne pour obtenir le nombre de couleurs
            String line = reader.readLine();
            int numColors = Integer.parseInt(line.trim());

            histogram = new double[numColors];

            // Lecture de la deuxième ligne pour obtenir les nombres de pixels par couleur
            line = reader.readLine();
            String[] values = line.split(" ");

            for (int i = 0; i < numColors; i++) {
                histogram[i] = Double.parseDouble(values[i]);
            }

            reader.close();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void setImage(ColorImage image) {
        int width = image.getWidth();
        int height = image.getHeight();

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                int[] pixel = image.getPixel(i, j);
                int index = calculateIndex(pixel[0], pixel[1], pixel[2]);
                //System.out.println("index############"+index);
                histogram[index]++;
            }
        }

    }

    public double[] getHistogram() {
        double totalPixels = 0.0;

        // Calculer la somme des éléments dans l'histogramme
        for (double count : histogram) {
            totalPixels += count;
        }
        //System.out.println("total pixels "+totalPixels);
        // Normaliser l'histogramme
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= totalPixels;
        }

        return histogram;
    }

    public double compare(ColorHistogram hist) {
        double intersection = 0.0;

        for (int i = 0; i < histogram.length; i++) {
            intersection += Math.min(this.getHistogram()[i], hist.getHistogram()[i]);
        }

        return intersection;
    }

    public void save(String filename) {
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(filename));

            // Écrire le nombre de couleurs sur la première ligne
            writer.write(histogram.length + "\n");

            // Écrire les nombres de pixels par couleur séparés par des espaces sur la deuxième ligne
            for (double value : histogram) {
                writer.write((int) value + " ");
            }

            writer.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private int calculateIndex(int red, int green, int blue) {
        return (red << (2 * d)) + (green << d) + blue;
    }
    private void normalizeHistogram(int totalPixels) {
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= totalPixels;
        }
    }

}
