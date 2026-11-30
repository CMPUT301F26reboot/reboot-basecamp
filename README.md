# Reboot-basecamp

Basecamp is an Android app for booking popular campsites fairly. Campsite owners list their sites and open lotteries for busy dates. Entrants join a lottery's waitlist, and when registration closes, winners are drawn at random and can book their stay. Admins keep the platform clean by moderating campsites, profiles, images, reviews, notifications and messages.                                                                                           
                                                                                                                                                                                                                                    
Built for CMPUT 301 (Fall 2026) by team **reboot**.                                                                                                                                                                               
                                                                                                                                                                                                                                    
                                                                                                                                                                                                                  
## Bonus Feature: Trip Companion
Once a stay is booked, the entrant gets a **Trip Overview** screen for that reservation:
- **Countdown** to check-in, or to check-out while the trip is on
- **Weather forecast** for each booked day: high/low, chance of rain, wind and a packing tip (from [Open-Meteo](https://open-meteo.com)]
- **Directions** to the campsite in the phone's maps app
- **Add to calendar** with the stay already filled in
- **Trip reminders** the day before and on the morning of check-in, which are skipped if the stay is cancelled


## Tech Stack                                                                                                                                                                                                                     
  - Kotlin and Jetpack Compose (Material 3)                                                                                                                                                                                 
  - Firebase Firestore  (Database)                                                                                                                                                                                                            
  - MapCompose with OpenStreetMap tiles                                                                                                                                                           
  - Open-Meteo for the weather forecast                                                                                                                                                                                             
  - JUnit and MockK for unit tests                                                                                                                                                                                                  
  - GitHub Actions for CI (`CodeTest.yml`) and lottery draws (`draw.yml`)
  

 ## Documentation (Wiki)                                                                                                                                                                                                           
  - [CRC Cards](https://github.com/CMPUT301F26reboot/reboot-basecamp/wiki/CRC-Cards)                                                                                                                                                
  - [UML Class Diagram](https://github.com/CMPUT301F26reboot/reboot-basecamp/wiki/Part-3-%E2%80%90-UML-Class-Diagram)                                                                                                               
  - [Sequences / Storyboard](https://github.com/CMPUT301F26reboot/reboot-basecamp/wiki/FINAL-SEQUENCES)                                                                                                                             
  - [Mockups & Screen Descriptions](https://github.com/CMPUT301F26reboot/reboot-basecamp/wiki/Part-4-%E2%80%90-FINAL-Screen-Descriptions)                                                                                           
  - [Meeting Logs](https://github.com/CMPUT301F26reboot/reboot-basecamp/wiki/Meeting-Logs)                                                                                                                                                                                                                             
                                                                                                                                                                                                                              
