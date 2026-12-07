School Navigation – Edmonton
Overview
School Navigation is a JavaFX application that uses ArcGIS Maps SDK for Java to help users explore Edmonton schools, restaurants, crime information, and walking routes.
How to Start the Application
1.	Extract the project.
2.	Open the project in IntelliJ IDEA.
3.	Open the project using its pom.xml file and allow Maven to download the required dependencies.
4.	Make sure the project SDK is set to Java 21.
5.	Check that the ArcGIS API key is configured in Main.java.
6.	Locate and run Launcher.java to start the application.
How to Use the Application
1. Select a School
•	Choose a school from the Select School dropdown.
•	The map displays the school location.
•	Use Return to School to return to the selected school.
2. View Restaurants
•	The Restaurants checkbox controls whether restaurant markers appear on the map.
•	Click a green restaurant marker to view its name and address.
•	Select a school and click Find Nearby Food to find the closest restaurant to that school.
3. View the Crime Heatmap
•	Open the Select Heatmap dropdown.
•	Select Crime Heatmap to display crime information on the map.
4. Find a Fastest Walking Route
•	Select a school.
•	Select a restaurant by clicking its marker or using Find Nearby Food.
•	Click Fastest Walking Route.
•	The application requests a walking route from ArcGIS and displays it as a blue line on the map.
5. Find a Lower-Risk Walking Route
•	Select a school and restaurant.
•	Click Find Safer Route.
•	The application compares the estimated crime risk of the fastest route with one alternative walking route.
•	If no lower-risk alternative is found, the application displays the fastest route only.
