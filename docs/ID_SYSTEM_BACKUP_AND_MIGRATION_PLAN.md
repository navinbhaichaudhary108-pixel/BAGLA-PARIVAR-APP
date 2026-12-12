# BAGLA PARIVAR — કાયમી Family ID અને Member ID સિસ્ટમ: બેકઅપ અને માઇગ્રેશન પ્લાન
# (Permanent Family ID & Member ID System — Backup & Non-Destructive Migration Plan)

## ૧. હાલના Firebase ડેટાબેઝનું માળખું (Existing Firestore Database Structure)

- **Firestore Named Database ID:** `ai-studio-android-baglapar-a47b7217-96ca-4e9b-9edc-e57630501592`
- **મુખ્ય કલેક્શન (Global Shared Space):**
  - `families/bagla_parivar_global/family_profiles/{profileId}` — પરિવાર રેકોર્ડ્સ (`familyCode`: `BF-0001`, ...)
  - `families/bagla_parivar_global/members/{memberId}` — સભ્ય રેકોર્ડ્સ (`memberCode`: `BF-YYYY-NK-0001` અથવા જૂનો `B-DDMM-XX-NNN`, `familyCode`: `BF-0001`)
  - `families/bagla_parivar_global/members_access/{uid}` — Role & Approval નિયંત્રણ (`SUPER_ADMIN`, `ADMIN`, `BRANCH_ADMIN`, `FAMILY_MEMBER`)
- **Backend-Only કાયમી ID રજિસ્ટ્રી અને કાઉન્ટર કલેક્શન (Cloud Functions દ્વારા જ લખાય છે):**
  - `id_counters/families` — એકમાત્ર Global Family Counter (`lastSerial`, `lastGeneratedId`; વર્ષે Reset થતો નથી)
  - `id_counters/members_{YYYY}` — દર વર્ષે 1 જાન્યુઆરીએ `0001` થી શરૂ થતો Global Yearly Member Counter (Initials મુજબ અલગ Counter નથી)
  - `id_registry_families/{BF-NNNN}` — Unique Family ID Registry (`status: ACTIVE | DELETED`)
  - `id_registry_members/{MemberID}` — Unique Member ID Registry (`status: ACTIVE | DELETED`)
  - `id_registry_member_serials/{YYYY}_{serial}` — Atomic Per-Year Global Serial Lock (Duplicate Serial અટકાવવા)
  - `id_idempotency_keys/{fam|mem}_{requestId}` — Duplicate Submit / Retry Protection
  - `id_generation_history/{entryId}` — કાયમી Registration & ID Generation History

---

## ૨. ID નિયમોનો સારાંશ (Permanent ID Rules Summary)

| નિયમ | Family ID (`BF-0001`) | Member ID (`BF-YYYY-NK-0001`) |
|---|---|---|
| ફોર્મેટ | `BF-0001`, `BF-0002`, ... | `BF-2026-NK-0001`, `BF-2026-RM-0002` |
| કાઉન્ટર | સમગ્ર DB માટે 1 Global Counter | તે વર્ષના તમામ સભ્યો માટે 1 Global Counter |
| નવા વર્ષે Reset | **ક્યારેય Reset નહીં** | **દર 1 જાન્યુઆરીએ `0001` થી શરૂ** |
| Initials (`NK`) | લાગુ નથી | સભ્યના પ્રથમ નામનો પ્રથમ English અક્ષર + પિતાના પ્રથમ નામનો પ્રથમ English અક્ષર (અટક ક્યારેય નહીં) |
| નામ / પિતા / અટક / પરિવાર બદલાય | **ID બદલાશે નહીં** | **ID બદલાશે નહીં** |
| મૃત્યુ અથવા Delete | **Deleted ID ફરી ક્યારેય ફાળવાશે નહીં** | **Deleted / સ્વર્ગસ્થ ID ફરી ક્યારેય ફાળવાશે નહીં** |
| હાલના જૂના ID (`B-DDMM-XX-NNN`) | સંપૂર્ણ સુરક્ષિત | સંપૂર્ણ સુરક્ષિત (આપમેળે બદલાશે નહીં) |

---

## ૩. ફેરફાર પહેલાં ફરજિયાત બેકઅપ પગલાં (Pre-Deployment Backup Procedure)

1. **એપમાંથી JSON બેકઅપ લો:**
   - Profile → `⚙️ એડવાન્સ અને બેકઅપ સેટિંગ્સ` → **સંપૂર્ણ પરિવાર ડેટા JSON બેકઅપ એક્સપોર્ટ કરો** પર ક્લિક કરીને સુરક્ષિત ફાઇલ સેવ કરો.
2. **Google Cloud / Firestore Export લો (Recommended Production Snapshot):**
   ```bash
   gcloud firestore export gs://<YOUR_BACKUP_BUCKET>/bagla-parivar-pre-id-migration-$(date +%Y%m%d-%H%M%S) \
     --database="ai-studio-android-baglapar-a47b7217-96ca-4e9b-9edc-e57630501592"
   ```
3. **બેકઅપ ચકાસો:** Export પૂર્ણ થયા બાદ ફાઇલ સાઇઝ અને કલેક્શનની સંખ્યા (`members`, `family_profiles`, `members_access`) ચકાસો.

---

## ૪. સુરક્ષિત નોન-ડિસ્ટ્રક્ટિવ માઇગ્રેશન અને ડિપ્લોયમેન્ટ (Safe Non-Destructive Rollout)

1. **Firestore Security Rules ડિપ્લોય કરો:**
   - `firestore.rules` માં પહેલેથી:
     - `immutableMemberCode()` અને `immutableFamilyCode()` લાગુ છે (એકવાર ફાળવાયેલો ID કોઈ બદલી શકતું નથી).
     - `id_counters`, `id_registry_families`, `id_registry_members`, `id_idempotency_keys`, `id_generation_history` પર Client લખાણ સંપૂર્ણ બંધ (`allow create, update, delete: if false;`) છે — સામાન્ય Admin પણ Counter કે Registry બદલી શકતો નથી.
2. **Firebase Cloud Functions ડિપ્લોય કરો (`functions/index.js`):**
   ```bash
   cd functions && npm install
   firebase deploy --only functions:allocateFamilyId,functions:allocateMemberId,functions:markIdRecordDeleted,functions:validateIdRegistry
   ```
3. **હાલના ડેટાની સુરક્ષા (Zero Overwrite Guarantee):**
   - હાલના કોઈપણ સભ્ય કે પરિવારના `memberCode` (`B-...` અથવા `BF-...`) કે `familyCode` (`BF-...`) આપમેળે બદલાતા નથી.
   - જો કોઈ જૂના રેકોર્ડમાં ID ખાલી હોય, તો માત્ર તેવા જ રેકોર્ડને ક્રમ મુજબ સૌથી વધુ હાલના Serial પછીનો નવો કાયમી ID ફાળવાય છે.
   - `allocateFamilyId` અને `allocateMemberId` હાલના ID ને `id_registry_*` માં રજિસ્ટર કરી Counter Floor અપડેટ રાખે છે જેથી ભવિષ્યમાં કોઈ ટકરાવ (Collision) ન થાય.
4. **Admin Panel માં વેલિડેશન ચલાવો:**
   - Profile → Admin Dashboard → **Family & Member ID સિસ્ટમ** → **ડુપ્લિકેટ ID વેલિડેશન ચલાવો** દબાવીને `0 Duplicate Family IDs • 0 Duplicate Member IDs` ખાતરી કરો.

---

## ૫. રોલબેક પ્લાન (Rollback Plan)

- જો કોઈ અણધારી સમસ્યા આવે તો:
  1. Cloud Functions ના નવા વર્ઝનને અગાઉના રિવિઝન પર રોલબેક કરો અથવા `gcloud firestore import` દ્વારા પગલું ૩ માં લીધેલો Firestore Backup રિસ્ટોર કરો.
  2. ક્યારેય `id_counters` ને ઓછા નંબર પર Reset ન કરવો — હંમેશા વર્તમાન મહત્તમ Serial થી આગળ જ વધવું જેથી Duplicate ID ન બને.
