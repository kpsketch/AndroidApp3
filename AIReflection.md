# AI Reflection – Assignment 5

## 1. How Did You Use AI in This Assignment?

I used ChatGPT as a tutor while creating my ParkingPal app. I used AI to help me understand how Android location services and device sensors work and to help with some of the Kotlin code.

I did not just copy everything without testing it. I added the code step by step, ran the app in the emulator, and made changes when something did not work as expected.

One example was when I was testing the saved parking location. At first, changing the emulator location did not update the location in my app correctly. I used AI to understand the problem and changed the location code so the app could receive updated GPS locations instead of only depending on an old saved location.

I also used AI to help understand how the accelerometer and magnetic field sensors can work together to calculate the phone's direction.

## 2. How Did You Understand, Verify, and Adapt the Code?

I verified the code by running the app in the Android emulator and testing each feature separately.

First, I tested the location permission and current GPS location. Then I saved a parking spot and changed the emulator's GPS location to simulate walking away from my car. I checked that the saved parking location stayed the same while my current location changed.

I also verified the distance calculation. For example, after changing the simulated location, the app calculated that I was about 2.38 km away from the saved parking spot.

One important improvement I made was changing the location handling so that the app could receive a fresh location instead of always using the last known location. I also added direction-to-car functionality using the phone's sensor data. This made the project more useful and helped me understand how GPS and sensors can work together.

## 3. What Did You Learn or Get Better At Through This Work?

This assignment helped me understand Android location services and sensors better. Before this assignment, I had not worked much with GPS location updates and calculating the distance between two locations.

I learned how latitude and longitude can be saved and then compared with the current location. I also learned how the accelerometer and magnetic field sensors can be combined to determine the direction the phone is facing.

Testing with the Android emulator was also useful. I learned how to change the emulator's GPS location and use it to test the app without physically travelling somewhere.

One thing that did not go smoothly was getting the updated GPS location at first. The app sometimes continued showing the previous location. Debugging that problem helped me understand the difference between using a last known location and requesting updated location information.

Overall, I feel more comfortable working with Android permissions, GPS, device sensors, SharedPreferences, and testing sensor-based features.