# Fuzzy 2 pastrat; Fuzzy 3 resetat la sursele originale

## Starea actuala

Fuzzy 2 este pastrat: comparatorul sinus/cosinus, PI, procesul modificat si
PID-ul integrat direct in PIController. GUI-ul clasic ramane activ.

Fuzzy 3 a fost readus EXACT la fisierele care existau in workspace inaintea
modificarilor mele, recuperate din backup-before-fidelity.zip:

| Clasa originala | Rol |
|---|---|
| RoomPlant | Modelul temperaturii camerei |
| HeaterTankPlant | Modelul apei din centrala |
| RTC | Controllerul temperaturii camerei |
| HTC | Controllerul temperaturii apei, varianta originala |
| WheatherInput | Generatorul original al intrarilor si scenariilor meteo |

ORC a fost eliminata. Extensia HTC PI, corectiile mele la RoomPlant/RTC/rezervor,
generatorul meteo modificat si experimentele de incalzire au fost eliminate.
Clasele originale au din nou constructia retelei in main, fara createNet.
Au si caile originale D:\PetriInputData; acestea vor trebui tratate explicit
cand refacem Fuzzy 3. Nu este prezentata aceasta baza drept o rezolvare terminata.

Demo-ul contine acum doar Comparator, PI initial, PI reglat, PI proces modificat
si PID din PNG. Testele si exportul automat privesc numai Fuzzy 2.

## Fisierele Fuzzy 2

- Comparator/ComparatorInput.java: genereaza sinus/cosinus.
- Comparator/Comparator.java: reteaua existenta T0 -> T1 -> TOut si iesirile P5/P6.
- OETPN_C/PIController.java: PI-ul original si completarea D in aceeasi clasa.
  Cautati GREEN D BRANCH: P12/P13/P14, T8[1] si T9, legatura P14->T3.
  T4 produce P7 si P12; T3 primeste P5 si P14, deci doua intrari.
- OETPN_C/Plant.java: procesul de ordinul intai cu coeficientii a,b.
- OETPN_C/OETPN.java: coordonatorul cu comunicatie TCP.
- OETPN_C/OETPNInput.java: fisierul referintei .55 -> .35.
- Lab23/Lab23Demo.java: launcherul celor cinci variante Fuzzy 2.
- Lab23/LabExperiments.java: reglarea ponderilor si exportul Fuzzy 2.
- Lab23/NetSupport.java si TimedSimulation.java: utilitare folosite de Fuzzy 2.

## Rulare Fuzzy 2

Din modulul Maven: .\run-lab23.ps1 pentru compilare, verificari si rezultate;
.\run-lab23.ps1 -Gui pentru launcher. In IntelliJ se poate rula Lab23Demo.
Manual: OETPNInput, Plant, PIController, OETPN. Apasati Start in Plant si
Controller, apoi in OETPN. PIController.main ruleaza implicit PID din PNG;
--pi selecteaza PI fara D, --pdf selecteaza coeficientul din PDF.

Referinta din demo: .55 pentru 25 esantioane, apoi .35; total 60. Pragul este
configurabil. Esantioanele de intrare nu sunt tick-uri interne. Graficele filtrate
sunt live; reteaua clasica foloseste implicit filtrul ALL.

Ponderi PI alese din grila de 30: .8 si -.4, gain=1.2. MAE pentru procesul
a=.5,b=.7: .020940 initial, .003817 reglat. Pentru a=.75,b=.4: .040587 initial,
.013150 reglat. Nu reprezinta optim global. PID-ul respecta ponderile din schema.

## Resetare sigura

Versiunea Fuzzy 3 eliminata, rezultatele sale si fisierele auxiliare sunt arhivate
in lab23-backup-before-fuzzy3-reset.zip. Sursele originale sunt cele din
src/DCS_FuzzyLab/RoomHeatingSystem. Codul modelelor Fuzzy 2 nu a fost rescris.
