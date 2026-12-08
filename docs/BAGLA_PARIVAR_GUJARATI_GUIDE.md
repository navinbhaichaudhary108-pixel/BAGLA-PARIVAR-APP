# બગલા પરિવાર (Bagla Parivar) – Android એપ અને APK વિતરણ માર્ગદર્શિકા

## ૧. પ્રોજેક્ટ ઓળખ (Project Identity)
- **એપ નામ:** Bagla Parivar (`બગલા પરિવાર`)
- **Application ID:** `com.baglaparivar.app`
- **પ્રારંભિક વર્ઝન:** `1.0.0` (Version Code: `1`)
- **ભાષા:** ગુજરાતી (પ્રાથમિક) અને English (ગૌણ)
- **ટેક્નોલોજી:** Native Android (Kotlin + Jetpack Compose + Material 3) + Firebase Auth (Google Sign-In) + Cloud Firestore + Firebase AI Logic (**BAGLA AI**)

## ૨. મુખ્ય સુવિધાઓ
1. **પરિવાર ડિરેક્ટરી (Family Directory):** ગુજરાતી અને અંગ્રેજી નામ, શાખા, પેઢી, બ્લડ ગ્રુપ ફિલ્ટર, ફોન કૉલ, શહેર, શિક્ષણ, વ્યવસાય, બિઝનેસ અને આરોગ્ય નોંધ.
2. **વંશાવળી અને સંબંધ શોધક (Family Tree & Relationship Finder):** પેઢી મુજબ વંશાવળી અને કોઈપણ બે સભ્યો વચ્ચેનો સંબંધ ગુજરાતી તથા અંગ્રેજીમાં આપમેળે શોધવાની સુવિધા.
3. **BAGLA AI (ગુજરાતી/અંગ્રેજી સહાયક):** Firebase AI Logic (`gemini-4-hydrogen` + `gemini-3.5-flash-lite` ઓટો-ફેલઓવર) દ્વારા તમારા પરિવારના લાઇવ ડેટા પરથી સીધા જવાબો.
4. **પ્રસંગો, જન્મદિવસ અને ગેલેરી:** પરિવારના જન્મદિવસ, લગ્નતિથિ, પ્રસંગો, સૂચનાઓ, દસ્તાવેજો અને સુરક્ષિત Android Photo Picker આધારિત ફોટો ગેલેરી.
5. **APK ડાઉનલોડ પોર્ટલ અને ઓટો-અપડેટ ચેક:** એડમિન દ્વારા મંજૂર થયેલું લેટેસ્ટ વર્ઝન, SHA-256 ચેકસમ અને નવા અપડેટ માટે ઇન-એપ નોટિફિકેશન.
6. **એડમિન APK મેનેજમેન્ટ સેન્ટર:** માત્ર સુપર એડમિન / રિલીઝ મેનેજર માટે નવા વર્ઝન રજિસ્ટર, પબ્લિશ, આર્કાઇવ, ન્યૂનતમ વર્ઝન પોલિસી અને બિલ્ડ લોગ મેનેજમેન્ટ.

## ૩. GitHub Actions CI/CD દ્વારા Signed Release APK બનાવવાની રીત
1. આ પ્રોજેક્ટને તમારા GitHub રિપોઝિટરીમાં Push કરો (`.github/workflows/android-apk-build.yml` પહેલેથી સામેલ છે).
2. તમારા કોમ્પ્યુટર પર એક જ વાર Release Keystore બનાવો (અને તેનું સુરક્ષિત બેકઅપ રાખો):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   base64 -w 0 my-upload-key.jks > keystore_base64.txt
   ```
3. GitHub Repository -> **Settings -> Secrets and variables -> Actions** માં નીચેના 3 Secrets ઉમેરો:
   - `RELEASE_KEYSTORE_BASE64`: `keystore_base64.txt` નો ટેક્સ્ટ
   - `STORE_PASSWORD`: Keystore નો પાસવર્ડ
   - `KEY_PASSWORD`: Key નો પાસવર્ડ
4. GitHub માં **Actions -> Bagla Parivar Android APK Build & Release -> Run workflow** ચલાવો.
5. તૈયાર થયેલ `bagla-parivar-release.apk` અને તેનો `SHA-256` ચેકસમ **APK મેનેજમેન્ટ સેન્ટર** માં પબ્લિશ કરો — બધા સભ્યોની એપમાં ઓટોમેટિક અપડેટ નોટિફિકેશન દેખાશે.
