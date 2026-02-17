package cit444;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;

public class HotelNamePreProcessor {

    private static final String SOURCE_PATH =
            "/Users/randylane/Documents/CIT444_HotelProject/data";
    private static final String OUTPUT_PATH =
            "/Users/randylane/Documents/CIT444_HotelProject/csv/HotelReviewImport.csv";

    public static void main(String[] args) throws IOException {

        PrintWriter outputFile = new PrintWriter(new File(OUTPUT_PATH));

        int id = 1;

        File sourceFolder = new File(SOURCE_PATH);
        if (!sourceFolder.isDirectory()) {
            System.out.println("SOURCE_PATH is not a directory: " + SOURCE_PATH);
            outputFile.close();
            return;
        }

        // loop over each city folder (beijing, chicago, london, etc.)
        for (File cityFolder : sourceFolder.listFiles()) {
            if (cityFolder == null || !cityFolder.isDirectory()) {
                continue;
            }

            // loop over each hotel file in that city folder
            for (File hotelFile : cityFolder.listFiles()) {
                if (hotelFile == null || !hotelFile.isFile()) {
                    continue;
                    
                }

                String fileName = hotelFile.getName();
                // e.g. "usa_illinois_chicago_abbott_hotel"
                String[] parts = fileName.split("_");

                // we expect: country_state_city_rest-of-name
                if (parts.length < 4) {
                    System.out.println("Skipping unexpected file name: " + fileName);
                    continue;
                }

                String country = parts[0];   
                String state   = parts[1];   
                String city    = parts[2];   

                // build the hotel name from the remaining pieces
                StringBuilder hotelNameBuilder = new StringBuilder();
                for (int i = 3; i < parts.length; i++) {
                    hotelNameBuilder.append(parts[i]);
                    if (i < parts.length - 1) {
                        hotelNameBuilder.append(" ");
                    }
                }
                String hotelName = hotelNameBuilder.toString().trim();

                // make things prettier (handle dashes like "new-york-city")
                country = country.replace('-', ' ');
                state   = state.replace('-', ' ');
                city    = city.replace('-', ' ');

                // build CSV line: id,country,state,city,hotel_name
                StringBuilder line = new StringBuilder();
                line.append(id++).append(",");
                line.append(country).append(",");
                line.append(state).append(",");
                line.append(city).append(",");
                line.append(hotelName);

                //log to console so you can see what's happening
                System.out.println(line.toString());

                // write to CSV
                outputFile.println(line.toString());
            }
        }

        outputFile.close();
        System.out.println("Done. CSV written to: " + OUTPUT_PATH);
    }
}