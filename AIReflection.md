# AI Reflection - Assignment 6: ParkingPal

## 1. How Did You Use AI in This Assignment?

I used ChatGPT as a tutor while continuing the development of my ParkingPal app for Assignment 6. Since I already had the basic GPS and sensor functionality from the previous assignment, I used AI mainly to help me improve the app and add more useful features.

One of the main features I worked on was a Live Map screen. I used AI to help me understand how to add MapLibre to the project and display the user's current location on the map. I also added markers for the current location and the saved parking location.

AI also helped me troubleshoot problems while developing the map. For example, sometimes the markers were working but were difficult to see because of the camera position or because information at the bottom of the screen covered part of the map. I made changes to the camera bounds and padding and tested the app again until both locations were visible.

I used AI as a guide, but I added the changes step by step and tested them in Android Studio instead of simply copying all the code at once.


## 2. How Did You Understand, Verify, and Adapt the Code?

I verified the new features by running ParkingPal in the Android emulator and testing different simulated GPS locations.

I first saved a parking location and then changed the emulator's current GPS location to represent walking away from the parked car. The app kept the saved parking location while updating my current location. It also calculated the distance between the two locations.

I then tested the Live Map feature. I checked that the map opened correctly, displayed the current location, displayed the parked car location, and showed both locations on the same map when they were separated.

During testing, I found that the map camera did not always position the markers properly. I adapted the code by changing the map bounds and camera padding so both markers could remain visible without being hidden behind the information area at the bottom of the screen.

I also fixed coding and layout problems as they appeared. I rebuilt and ran the project after making changes to make sure the application still worked correctly.


## 3. What Did You Learn or Get Better At Through This Work?

Assignment 6 helped me understand how an existing Android application can be improved instead of starting a completely new project.

I learned how to integrate a map into an Android app using MapLibre and how latitude and longitude values can be converted into positions on a map. I also learned how to add and update map markers and automatically adjust the camera so multiple locations can be displayed.

I became more comfortable working with GPS updates, Android permissions, SharedPreferences, device sensor information, and multiple activities. I also learned more about activity lifecycle methods because the Live Map needs to start and stop location updates correctly when the user enters or leaves the screen.

The debugging process was also useful. Some problems were not actual build errors but visual problems, such as a marker being hidden or the map camera being positioned incorrectly. Testing these problems helped me understand that Android development requires checking both the code and the actual behaviour of the app.

Overall, Assignment 6 helped me become more comfortable adding a larger feature to an existing Android project, testing it, debugging problems, and improving the user experience.