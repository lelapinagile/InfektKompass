package com.salk.aris_backend.datamanagement.internal;

import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import com.salk.aris_backend.datamanagement.internal.entity.TypeCommonPathogenLink;
import com.salk.aris_backend.datamanagement.internal.entity.TypeSystemLink;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import com.salk.aris_backend.datamanagement.internal.repository.AntiInfectiveRepository;
import com.salk.aris_backend.datamanagement.internal.repository.CategoryRestrictorRepository;
import com.salk.aris_backend.datamanagement.internal.repository.CommonPathogenRepository;
import com.salk.aris_backend.datamanagement.internal.repository.EventtypeRepository;
import com.salk.aris_backend.datamanagement.internal.repository.MedDoseRepository;
import com.salk.aris_backend.datamanagement.internal.repository.RouteRepository;
import com.salk.aris_backend.datamanagement.internal.repository.SystemRepository;
import com.salk.aris_backend.datamanagement.internal.repository.SystemTypeLinkRepository;
import com.salk.aris_backend.datamanagement.internal.repository.TreatmentRepository;
import com.salk.aris_backend.datamanagement.internal.repository.TypeCommonPathogensLinkRepository;
import com.salk.aris_backend.datamanagement.internal.repository.TypeRepository;
import com.salk.aris_backend.datamanagement.internal.repository.UnitDoseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Inserts a large bulk of test data for all data-management entities.
 * <p>
 * <b>ONLY active when the Spring profile "test" is active.</b>
 * <p>
 * Inserted entities (target: ≥ 10 000 total DB rows):
 * <ul>
 *   <li>Routes (Applikationswege) – 12 entries</li>
 *   <li>CategoryRestrictors (Einschränkungskategorien) – 5 entries</li>
 *   <li>AntiInfectives + UnitDoses (Antiinfektiva + Einheitsdosen) – ~62 substances, ~130 unit-doses</li>
 *   <li>CommonPathogens (Häufige Erreger) – 70 entries</li>
 *   <li>Systems (Organsysteme) – 20 entries</li>
 *   <li>EventTypes – reuses existing ones (ID 1 = Prophylaxe, ID 2 = Therapie)</li>
 *   <li>Root Types (Diagnosebaum Ebene 1) – 20 entries</li>
 *   <li>Child Types (Diagnosebaum Ebene 2) – ~220 entries</li>
 *   <li>Treatments (5 per Type) – ~1 200 entries</li>
 *   <li>MedDoses (3–5 per Treatment) – ~5 000 entries</li>
 *   <li>TypeSystemLinks (3 per Type) – ~720 entries</li>
 *   <li>TypeCommonPathogenLinks (5 per Type) – ~1 200 entries</li>
 * </ul>
 */
@Profile({"test", "testServerCreateDB"})
@Order(100)
@Component
public class DataManagementBulkTestDataInserter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataManagementBulkTestDataInserter.class);

    private final RouteRepository routeRepository;
    private final CategoryRestrictorRepository categoryRestrictorRepository;
    private final AntiInfectiveRepository antiInfectiveRepository;
    private final UnitDoseRepository unitDoseRepository;
    private final CommonPathogenRepository commonPathogenRepository;
    private final SystemRepository systemRepository;
    private final EventtypeRepository eventtypeRepository;
    private final TypeRepository typeRepository;
    private final TreatmentRepository treatmentRepository;
    private final MedDoseRepository medDoseRepository;
    private final SystemTypeLinkRepository systemTypeLinkRepository;
    private final TypeCommonPathogensLinkRepository typeCommonPathogensLinkRepository;

    public DataManagementBulkTestDataInserter(
            RouteRepository routeRepository,
            CategoryRestrictorRepository categoryRestrictorRepository,
            AntiInfectiveRepository antiInfectiveRepository,
            UnitDoseRepository unitDoseRepository,
            CommonPathogenRepository commonPathogenRepository,
            SystemRepository systemRepository,
            EventtypeRepository eventtypeRepository,
            TypeRepository typeRepository,
            TreatmentRepository treatmentRepository,
            MedDoseRepository medDoseRepository,
            SystemTypeLinkRepository systemTypeLinkRepository,
            TypeCommonPathogensLinkRepository typeCommonPathogensLinkRepository) {
        this.routeRepository = routeRepository;
        this.categoryRestrictorRepository = categoryRestrictorRepository;
        this.antiInfectiveRepository = antiInfectiveRepository;
        this.unitDoseRepository = unitDoseRepository;
        this.commonPathogenRepository = commonPathogenRepository;
        this.systemRepository = systemRepository;
        this.eventtypeRepository = eventtypeRepository;
        this.typeRepository = typeRepository;
        this.treatmentRepository = treatmentRepository;
        this.medDoseRepository = medDoseRepository;
        this.systemTypeLinkRepository = systemTypeLinkRepository;
        this.typeCommonPathogensLinkRepository = typeCommonPathogensLinkRepository;
    }

    // ===========================================================================
    // Entry Point
    // ===========================================================================

    @Override
    @Transactional
    public void run(String... args) {
        log.info("▶ DataManagementBulkTestDataInserter starting (profile=test) ...");

        List<Route>              routes         = insertRoutes();
        List<CategoryRestrictor> restrictors    = insertCategoryRestrictors();
        List<AntiInfective>      antiInfectives = insertAntiInfectives(routes, restrictors);
        List<CommonPathogen>     pathogens      = insertCommonPathogens();
        List<com.salk.aris_backend.datamanagement.internal.entity.System> systems = insertSystems();
        List<EventType>          eventTypes     = ensureEventTypes();
        List<Type>               rootTypes      = insertRootTypes(eventTypes);
        List<Type>               childTypes     = insertChildTypes(rootTypes, eventTypes);
        List<Type>               allTypes       = new ArrayList<>(rootTypes);
        allTypes.addAll(childTypes);

        insertTreatmentsWithMedDoses(allTypes, antiInfectives);
        insertTypeSystemLinks(allTypes, systems);
        insertTypePathogenLinks(allTypes, pathogens);

        log.info("✅ DataManagementBulkTestDataInserter finished. Target: ≥ 10 000 DB rows.");
    }

    // ===========================================================================
    // Routes  (12 entries)
    // ===========================================================================

    private static final String[] ROUTE_NAMES = {
            "i.v.", "p.o.", "i.m.", "s.c.", "inhalativ",
            "topisch", "rektal", "transdermal", "sublingual", "intrathecal",
            "intranasal", "intraarticulär"
    };

    private List<Route> insertRoutes() {
        List<Route> all = routeRepository.findAll();
        for (String name : ROUTE_NAMES) {
            boolean exists = all.stream().anyMatch(r -> r.getName().equalsIgnoreCase(name));
            if (!exists) {
                Route r = new Route();
                r.setName(name);
                routeRepository.save(r);
            }
        }
        log.info("  Routes total: {}", routeRepository.count());
        return routeRepository.findAll();
    }

    // ===========================================================================
    // CategoryRestrictors  (5 entries)
    // ===========================================================================

    /** { name, color, description } */
    private static final String[][] RESTRICTOR_DATA = {
            {"Grün",    "#28a745", "Uneingeschränkt verwendbar – keine Restriktionen"},
            {"Gelb",    "#ffc107", "Nur mit Rücksprache – Beratung empfohlen"},
            {"Rot",     "#dc3545", "Nur nach Genehmigung durch Infektiologie"},
            {"Blau",    "#007bff", "Reserveantibiotikum – strenge Indikation"},
            {"Grau",    "#6c757d", "Außer Handel / nur auf explizite Anfrage"},
    };

    private List<CategoryRestrictor> insertCategoryRestrictors() {
        List<CategoryRestrictor> all = categoryRestrictorRepository.findAll();
        for (String[] d : RESTRICTOR_DATA) {
            boolean exists = all.stream()
                    .anyMatch(c -> c.getName() != null && c.getName().equalsIgnoreCase(d[0]));
            if (!exists) {
                CategoryRestrictor cr = new CategoryRestrictor();
                cr.setName(d[0]);
                cr.setColor(d[1]);
                cr.setDescription(d[2]);
                categoryRestrictorRepository.save(cr);
            }
        }
        log.info("  CategoryRestrictors total: {}", categoryRestrictorRepository.count());
        return categoryRestrictorRepository.findAll();
    }

    // ===========================================================================
    // AntiInfectives + UnitDoses  (~60 substances)
    // ===========================================================================

    /**
     * Inner records for concise data definition.
     * UDDef: name, adultDose, highDose, comment, routeIdx (into ROUTE_NAMES), restrictorIdx
     */
    private record UDDef(String name, String adultDose, String highDose, String comment, int routeIdx, int restrictorIdx) {}
    private record AIDef(String ingredient, UDDef[] doses) {}

    private static final AIDef[] AI_DEFS = {
            // ---- Penicilline ----
            new AIDef("Amoxicillin", new UDDef[]{
                    new UDDef("Amoxicillin 500 mg p.o.",  "500 mg alle 8 h",  "1 g alle 8 h",   "",           1, 0),
                    new UDDef("Amoxicillin 1000 mg p.o.", "1 g alle 8 h",     "2 g alle 8 h",   "Hochdosis",  1, 0),
                    new UDDef("Amoxicillin 2 g i.v.",     "2 g alle 8 h",     "4 g alle 8 h",   "i.v.",       0, 0)}),
            new AIDef("Amoxicillin/Clavulansäure", new UDDef[]{
                    new UDDef("Amoxiclav 625 mg",         "625 mg alle 8 h",  "1,2 g alle 8 h", "",           1, 1),
                    new UDDef("Amoxiclav 1,2 g i.v.",     "1,2 g alle 8 h",   "2,2 g alle 8 h", "i.v. Gabe",  0, 1)}),
            new AIDef("Ampicillin/Sulbactam", new UDDef[]{
                    new UDDef("Unacid 3 g i.v.",          "3 g alle 8 h",     "3 g alle 6 h",   "",           0, 1),
                    new UDDef("Unacid 750 mg p.o.",       "750 mg alle 8 h",  "1,5 g alle 8 h", "",           1, 1)}),
            new AIDef("Piperacillin/Tazobactam", new UDDef[]{
                    new UDDef("Pip/Taz 4,5 g",            "4,5 g alle 8 h",   "4,5 g alle 6 h", "Sepsis",     0, 2),
                    new UDDef("Pip/Taz 2,25 g",           "2,25 g alle 6 h",  "4,5 g alle 6 h", "Niedrigdosis",0,1)}),
            new AIDef("Benzylpenicillin", new UDDef[]{
                    new UDDef("Penicillin G 5 Mio IE",    "5 Mio IE alle 6 h","10 Mio IE alle 6 h","Endokarditis",0,0),
                    new UDDef("Penicillin G 10 Mio IE",   "10 Mio IE alle 6 h","30 Mio IE/Tag",   "Meningitis", 0, 0)}),
            new AIDef("Flucloxacillin", new UDDef[]{
                    new UDDef("Flucloxacillin 1 g i.v.",  "1 g alle 6 h",     "2 g alle 4 h",   "MSSA",       0, 0),
                    new UDDef("Flucloxacillin 500 mg p.o.","500 mg alle 6 h", "1 g alle 6 h",   "",           1, 0)}),
            // ---- Cephalosporine ----
            new AIDef("Cefazolin", new UDDef[]{
                    new UDDef("Cefazolin 2 g",            "2 g alle 8 h",     "3 g alle 8 h",   "",           0, 0),
                    new UDDef("Cefazolin 1 g Prophylaxe", "1 g Einmaldosis",  "3 g Einmaldosis","periop.",    0, 0)}),
            new AIDef("Cefuroxim", new UDDef[]{
                    new UDDef("Cefuroxim 500 mg p.o.",    "500 mg alle 12 h", "750 mg alle 12 h","",          1, 0),
                    new UDDef("Cefuroxim 1,5 g i.v.",     "1,5 g alle 8 h",   "1,5 g alle 6 h", "i.v.",      0, 0)}),
            new AIDef("Ceftriaxon", new UDDef[]{
                    new UDDef("Ceftriaxon 2 g",           "2 g 1x täglich",   "4 g 1x täglich", "",           0, 1),
                    new UDDef("Ceftriaxon 1 g",           "1 g 1x täglich",   "2 g 1x täglich", "ambulant",   0, 0)}),
            new AIDef("Cefotaxim", new UDDef[]{
                    new UDDef("Cefotaxim 2 g",            "2 g alle 8 h",     "3 g alle 6 h",   "Meningitis", 0, 1),
                    new UDDef("Cefotaxim 1 g",            "1 g alle 8 h",     "2 g alle 8 h",   "",           0, 0)}),
            new AIDef("Ceftazidim", new UDDef[]{
                    new UDDef("Ceftazidim 2 g",           "2 g alle 8 h",     "3 g alle 8 h",   "Pseudomonas",0, 2),
                    new UDDef("Ceftazidim/Avibactam 2,5 g","2,5 g alle 8 h",  "2,5 g alle 6 h", "Reserve",    0, 3)}),
            new AIDef("Cefepim", new UDDef[]{
                    new UDDef("Cefepim 2 g",              "2 g alle 12 h",    "2 g alle 8 h",   "Febr. Neutropenie",0,2)}),
            new AIDef("Ceftarolin", new UDDef[]{
                    new UDDef("Ceftarolin 600 mg",        "600 mg alle 12 h", "600 mg alle 8 h","MRSA aktiv", 0, 3)}),
            // ---- Carbapeneme ----
            new AIDef("Imipenem/Cilastatin", new UDDef[]{
                    new UDDef("Imipenem 500 mg",          "500 mg alle 6 h",  "1 g alle 6 h",   "Reserve",    0, 3),
                    new UDDef("Imipenem 1 g",             "1 g alle 8 h",     "1 g alle 6 h",   "Schwer",     0, 3)}),
            new AIDef("Meropenem", new UDDef[]{
                    new UDDef("Meropenem 1 g",            "1 g alle 8 h",     "2 g alle 8 h",   "Reserve",    0, 3),
                    new UDDef("Meropenem 2 g",            "2 g alle 8 h",     "2 g alle 6 h",   "Hochdosis",  0, 3)}),
            new AIDef("Ertapenem", new UDDef[]{
                    new UDDef("Ertapenem 1 g",            "1 g 1x täglich",   "1 g 1x täglich", "ambulant",   0, 2)}),
            new AIDef("Meropenem/Vaborbactam", new UDDef[]{
                    new UDDef("Vabomere 4 g",             "4 g alle 8 h",     "4 g alle 8 h",   "KPC-KP",     0, 3)}),
            // ---- Glykopeptide ----
            new AIDef("Vancomycin", new UDDef[]{
                    new UDDef("Vancomycin i.v.",          "15–20 mg/kg alle 12 h","25–30 mg/kg alle 12 h","TDM",0,3),
                    new UDDef("Vancomycin p.o.",          "125 mg alle 6 h",  "500 mg alle 6 h","C. diff.",   1, 2)}),
            new AIDef("Teicoplanin", new UDDef[]{
                    new UDDef("Teicoplanin 400 mg",       "400 mg 1x täglich","800 mg 1x täglich","MRSA",     0, 3)}),
            new AIDef("Dalbavancin", new UDDef[]{
                    new UDDef("Dalbavancin 1500 mg",      "1500 mg Einmaldosis","1500 mg Einmaldosis","Langzeit",0,3)}),
            // ---- Oxazolidinone ----
            new AIDef("Linezolid", new UDDef[]{
                    new UDDef("Linezolid 600 mg i.v.",    "600 mg alle 12 h", "600 mg alle 12 h","MRSA/VRE",  0, 3),
                    new UDDef("Linezolid 600 mg p.o.",    "600 mg alle 12 h", "600 mg alle 12 h","oral",      1, 3)}),
            // ---- Lipopeptide ----
            new AIDef("Daptomycin", new UDDef[]{
                    new UDDef("Daptomycin 6 mg/kg",       "6 mg/kg 1x tägl.", "10 mg/kg 1x tägl.","Reserve", 0, 3),
                    new UDDef("Daptomycin 10 mg/kg",      "10 mg/kg 1x tägl.","12 mg/kg 1x tägl.","Endokard.",0,3)}),
            // ---- Aminoglykoside ----
            new AIDef("Gentamicin", new UDDef[]{
                    new UDDef("Gentamicin 5 mg/kg",       "5 mg/kg 1x tägl.", "7 mg/kg 1x tägl.","TDM",       0, 2)}),
            new AIDef("Amikacin", new UDDef[]{
                    new UDDef("Amikacin 15–20 mg/kg",     "15 mg/kg 1x tägl.","20 mg/kg 1x tägl.","Reserve",  0, 2)}),
            new AIDef("Tobramycin", new UDDef[]{
                    new UDDef("Tobramycin inhalativ",     "300 mg alle 12 h", "300 mg alle 12 h","CF",         4, 2),
                    new UDDef("Tobramycin i.v.",          "5 mg/kg 1x tägl.", "7 mg/kg 1x tägl.","i.v.",       0, 2)}),
            // ---- Fluorchinolone ----
            new AIDef("Ciprofloxacin", new UDDef[]{
                    new UDDef("Cipro 500 mg p.o.",        "500 mg alle 12 h", "750 mg alle 12 h", "",          1, 1),
                    new UDDef("Cipro 400 mg i.v.",        "400 mg alle 12 h", "400 mg alle 8 h",  "i.v.",      0, 1)}),
            new AIDef("Levofloxacin", new UDDef[]{
                    new UDDef("Levo 500 mg p.o.",         "500 mg 1x tägl.",  "500 mg alle 12 h", "",          1, 1),
                    new UDDef("Levo 500 mg i.v.",         "500 mg 1x tägl.",  "500 mg alle 12 h", "i.v.",      0, 1)}),
            new AIDef("Moxifloxacin", new UDDef[]{
                    new UDDef("Moxifloxacin 400 mg",      "400 mg 1x tägl.",  "400 mg 1x tägl.",  "Atemwege",  1, 1)}),
            new AIDef("Norfloxacin", new UDDef[]{
                    new UDDef("Norfloxacin 400 mg",       "400 mg alle 12 h", "400 mg alle 12 h", "HWI",       1, 0)}),
            // ---- Makrolide ----
            new AIDef("Azithromycin", new UDDef[]{
                    new UDDef("Azithro 500 mg",           "500 mg 1x tägl.",  "500 mg 1x tägl.",  "3-Tages-Kur",1,0)}),
            new AIDef("Clarithromycin", new UDDef[]{
                    new UDDef("Clarithro 500 mg",         "500 mg alle 12 h", "500 mg alle 12 h", "",           1, 0),
                    new UDDef("Clarithro 500 mg i.v.",    "500 mg alle 12 h", "500 mg alle 12 h", "i.v.",       0, 1)}),
            new AIDef("Erythromycin", new UDDef[]{
                    new UDDef("Erythromycin 500 mg",      "500 mg alle 6 h",  "1 g alle 6 h",     "",           1, 0)}),
            // ---- Tetracycline ----
            new AIDef("Doxycyclin", new UDDef[]{
                    new UDDef("Doxycyclin 100 mg",        "100 mg alle 12 h", "100 mg alle 12 h", "",           1, 0),
                    new UDDef("Doxycyclin 200 mg i.v.",   "200 mg 1x tägl.",  "200 mg 1x tägl.",  "i.v.",       0, 0)}),
            new AIDef("Tigecyclin", new UDDef[]{
                    new UDDef("Tigecyclin 50 mg",         "50 mg alle 12 h",  "100 mg alle 12 h", "Reserve MDR",0,3)}),
            new AIDef("Minocyclin", new UDDef[]{
                    new UDDef("Minocyclin 100 mg",        "100 mg alle 12 h", "200 mg alle 12 h", "Acinetobacter",1,2)}),
            // ---- Nitroimidazole ----
            new AIDef("Metronidazol", new UDDef[]{
                    new UDDef("Metronidazol 500 mg p.o.", "500 mg alle 8 h",  "800 mg alle 8 h",  "",           1, 0),
                    new UDDef("Metronidazol 500 mg i.v.", "500 mg alle 8 h",  "500 mg alle 6 h",  "i.v.",       0, 0)}),
            // ---- Sulfonamide ----
            new AIDef("Trimethoprim/Sulfamethoxazol", new UDDef[]{
                    new UDDef("TMP/SMX 960 mg",           "960 mg alle 12 h", "1920 mg alle 12 h","PCP",        1, 0),
                    new UDDef("TMP/SMX 1920 mg i.v.",     "1920 mg alle 12 h","3840 mg/Tag",      "PCP schwer", 0, 0)}),
            new AIDef("Fosfomycin", new UDDef[]{
                    new UDDef("Fosfomycin 3 g p.o.",      "3 g Einmaldosis",  "3 g alle 48 h",    "Zystitis",   1, 0),
                    new UDDef("Fosfomycin 8 g i.v.",      "8 g alle 8 h",     "8 g alle 6 h",     "Schwer",     0, 2)}),
            new AIDef("Nitrofurantoin", new UDDef[]{
                    new UDDef("Nitrofurantoin 100 mg ret.","100 mg alle 12 h", "100 mg alle 8 h",  "HWI",        1, 0)}),
            // ---- Clindamycin ----
            new AIDef("Clindamycin", new UDDef[]{
                    new UDDef("Clinda 600 mg p.o.",       "600 mg alle 8 h",  "900 mg alle 8 h",  "",           1, 1),
                    new UDDef("Clinda 600 mg i.v.",       "600 mg alle 8 h",  "900 mg alle 8 h",  "i.v.",       0, 1)}),
            // ---- Polymyxine ----
            new AIDef("Colistin", new UDDef[]{
                    new UDDef("Colistin i.v. (CMS)",      "9 Mio IE Loading", "4,5 Mio IE alle 12 h","MDR GNB", 0, 3),
                    new UDDef("Colistin inhalativ",       "1 Mio IE alle 12 h","2 Mio IE alle 12 h","Beatmung",  4, 3)}),
            // ---- Antifungale ----
            new AIDef("Fluconazol", new UDDef[]{
                    new UDDef("Fluconazol 200 mg p.o.",   "200 mg 1x tägl.",  "400 mg 1x tägl.",  "Candida",    1, 2),
                    new UDDef("Fluconazol 400 mg i.v.",   "400 mg 1x tägl.",  "800 mg 1x tägl.",  "invasiv",    0, 2)}),
            new AIDef("Voriconazol", new UDDef[]{
                    new UDDef("Vori 200 mg p.o.",         "200 mg alle 12 h", "300 mg alle 12 h", "Aspergillose",1,3),
                    new UDDef("Vori 4 mg/kg i.v.",        "4 mg/kg alle 12 h","6 mg/kg alle 12 h","Loading i.v.",0,3)}),
            new AIDef("Posaconazol", new UDDef[]{
                    new UDDef("Posaconazol 300 mg",       "300 mg 1x tägl.",  "300 mg 1x tägl.",  "Salvage",    1, 3)}),
            new AIDef("Isavuconazol", new UDDef[]{
                    new UDDef("Isavuconazol 200 mg",      "200 mg alle 8 h (Loading)","200 mg 1x tägl.","IFI",  1, 3)}),
            new AIDef("Caspofungin", new UDDef[]{
                    new UDDef("Caspofungin 50 mg",        "50 mg 1x tägl.",   "70 mg 1x tägl.",   "Candida/Asperg.",0,3)}),
            new AIDef("Micafungin", new UDDef[]{
                    new UDDef("Micafungin 100 mg",        "100 mg 1x tägl.",  "150 mg 1x tägl.",  "Candida",    0, 3)}),
            new AIDef("Anidulafungin", new UDDef[]{
                    new UDDef("Anidulafungin 100 mg",     "100 mg 1x tägl.",  "200 mg 1x tägl.",  "Loading",    0, 3)}),
            new AIDef("Amphotericin B liposomal", new UDDef[]{
                    new UDDef("AmBisome 3 mg/kg",         "3 mg/kg 1x tägl.", "5 mg/kg 1x tägl.", "Zygomykose", 0, 3)}),
            // ---- Antivirale ----
            new AIDef("Aciclovir", new UDDef[]{
                    new UDDef("Aciclovir 5 mg/kg i.v.",   "5 mg/kg alle 8 h", "15 mg/kg alle 8 h","HSV/VZV",   0, 2),
                    new UDDef("Aciclovir 800 mg p.o.",    "800 mg 5x tägl.",  "800 mg 5x tägl.",  "VZV oral",   1, 1)}),
            new AIDef("Valaciclovir", new UDDef[]{
                    new UDDef("Valaciclovir 1000 mg",     "1000 mg alle 8 h", "1000 mg alle 8 h", "VZV",        1, 1)}),
            new AIDef("Ganciclovir", new UDDef[]{
                    new UDDef("Ganciclovir 5 mg/kg i.v.", "5 mg/kg alle 12 h","5 mg/kg alle 12 h","CMV Induktion",0,2)}),
            new AIDef("Valganciclovir", new UDDef[]{
                    new UDDef("Valganciclovir 900 mg",    "900 mg alle 12 h", "900 mg alle 12 h", "CMV oral",   1, 2)}),
            new AIDef("Foscarnet", new UDDef[]{
                    new UDDef("Foscarnet 90 mg/kg",       "90 mg/kg alle 12 h","180 mg/kg/Tag",   "CMV/HSV res.",0,3)}),
            new AIDef("Oseltamivir", new UDDef[]{
                    new UDDef("Oseltamivir 75 mg",        "75 mg alle 12 h",  "150 mg alle 12 h", "Influenza",  1, 1)}),
            new AIDef("Remdesivir", new UDDef[]{
                    new UDDef("Remdesivir 200 mg i.v.",   "200 mg Tag 1, dann 100 mg","200 mg/Tag","SARS-CoV-2",0,3)}),
            // ---- Antiparasitäre ----
            new AIDef("Chloroquin", new UDDef[]{
                    new UDDef("Chloroquin 250 mg",        "250 mg 1x tägl.",  "500 mg 1x tägl.",  "Malaria Prophyl.",1,1)}),
            new AIDef("Atovaquon/Proguanil", new UDDef[]{
                    new UDDef("Malarone 250/100 mg",      "1 Tab. 1x tägl.",  "1 Tab. 1x tägl.",  "Malaria Prophyl.",1,1)}),
    };

    private List<AntiInfective> insertAntiInfectives(List<Route> routes, List<CategoryRestrictor> restrictors) {
        List<AntiInfective> existing = antiInfectiveRepository.findAll();
        for (AIDef def : AI_DEFS) {
            boolean exists = existing.stream()
                    .anyMatch(a -> def.ingredient().equalsIgnoreCase(a.getActiveIngredient()));
            if (exists) continue;

            AntiInfective ai = new AntiInfective();
            ai.setActiveIngredient(def.ingredient());
            ai = antiInfectiveRepository.save(ai);

            for (UDDef ud : def.doses()) {
                UnitDose unitDose = new UnitDose();
                unitDose.setName(ud.name());
                unitDose.setAdultDose(ud.adultDose());
                unitDose.setHighDose(ud.highDose());
                unitDose.setComment(ud.comment());
                unitDose.setAntiInfective(ai);
                if (!restrictors.isEmpty()) {
                    int rIdx = ud.restrictorIdx() < restrictors.size() ? ud.restrictorIdx() : 0;
                    unitDose.setCategoryRestrictor(restrictors.get(rIdx));
                }
                UnitDose savedUD = unitDoseRepository.save(unitDose);
                if (!routes.isEmpty()) {
                    int routeIdx = ud.routeIdx() < routes.size() ? ud.routeIdx() : 0;
                    savedUD.addRoute(routes.get(routeIdx));
                    unitDoseRepository.save(savedUD);
                }
            }
        }
        log.info("  AntiInfectives total: {}", antiInfectiveRepository.count());
        return antiInfectiveRepository.findAll();
    }

    // ===========================================================================
    // CommonPathogens  (50 entries)
    // ===========================================================================

    private static final String[] PATHOGEN_NAMES = {
            // Gram-positiv
            "Staphylococcus aureus (MSSA)",
            "Staphylococcus aureus (MRSA)",
            "Staphylococcus epidermidis",
            "Staphylococcus haemolyticus",
            "Staphylococcus lugdunensis",
            "Streptococcus pneumoniae",
            "Streptococcus pyogenes (Gruppe A)",
            "Streptococcus agalactiae (Gruppe B)",
            "Streptococcus viridans-Gruppe",
            "Streptococcus bovis (S. gallolyticus)",
            "Enterococcus faecalis",
            "Enterococcus faecium (VRE)",
            "Listeria monocytogenes",
            "Bacillus cereus",
            "Clostridium difficile",
            "Clostridium perfringens",
            "Clostridioides difficile (ribotype 027)",
            // Gram-negativ
            "Escherichia coli",
            "Escherichia coli (ESBL+)",
            "Escherichia coli (MRGN 3/4)",
            "Klebsiella pneumoniae",
            "Klebsiella pneumoniae (KPC+)",
            "Klebsiella pneumoniae (NDM+)",
            "Klebsiella oxytoca",
            "Pseudomonas aeruginosa",
            "Pseudomonas aeruginosa (MDR)",
            "Acinetobacter baumannii (MDR)",
            "Enterobacter cloacae",
            "Enterobacter aerogenes (Klebsiella aerogenes)",
            "Citrobacter freundii",
            "Citrobacter koseri",
            "Serratia marcescens",
            "Proteus mirabilis",
            "Morganella morganii",
            "Providencia stuartii",
            "Haemophilus influenzae",
            "Haemophilus influenzae (ß-Laktamase+)",
            "Moraxella catarrhalis",
            "Neisseria gonorrhoeae",
            "Neisseria meningitidis",
            "Bacteroides fragilis",
            "Prevotella sp.",
            "Fusobacterium nucleatum",
            "Stenotrophomonas maltophilia",
            "Burkholderia cepacia",
            "Legionella pneumophila",
            "Helicobacter pylori",
            // Pilze
            "Candida albicans",
            "Candida glabrata (Nakaseomyces glabr.)",
            "Candida krusei (Pichia kudriavzevii)",
            "Candida tropicalis",
            "Candida parapsilosis",
            "Candida auris",
            "Aspergillus fumigatus",
            "Aspergillus flavus",
            "Aspergillus terreus",
            "Mucor sp. / Rhizopus sp.",
            "Cryptococcus neoformans",
            "Pneumocystis jirovecii",
            // Viren
            "Herpes simplex Virus Typ 1 (HSV-1)",
            "Herpes simplex Virus Typ 2 (HSV-2)",
            "Varizella-Zoster-Virus (VZV)",
            "Cytomegalovirus (CMV)",
            "Epstein-Barr-Virus (EBV)",
            "Influenza A",
            "Influenza B",
            "SARS-CoV-2",
            "Respiratory Syncytial Virus (RSV)",
            "Norovirus",
    };

    private List<CommonPathogen> insertCommonPathogens() {
        List<CommonPathogen> existing = commonPathogenRepository.findAll();
        for (String name : PATHOGEN_NAMES) {
            boolean exists = existing.stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
            if (!exists) {
                CommonPathogen cp = new CommonPathogen();
                cp.setName(name);
                commonPathogenRepository.save(cp);
            }
        }
        log.info("  CommonPathogens total: {}", commonPathogenRepository.count());
        return commonPathogenRepository.findAll();
    }

    // ===========================================================================
    // Systems  (20 entries)
    // ===========================================================================

    /** { name, comment } */
    private static final String[][] SYSTEM_DATA = {
            {"Obere Atemwege",              "Nase, Pharynx, Larynx, Sinus"},
            {"Untere Atemwege",             "Trachea, Bronchien, Lunge, Pleura"},
            {"Harnwege (untere)",           "Blase, Harnröhre"},
            {"Harnwege (obere)",            "Nieren, Ureteren, Nierenbecken"},
            {"Haut und Weichteile",         "Epidermis, Dermis, Subkutis, Muskeln, Faszien"},
            {"ZNS",                         "Gehirn, Rückenmark, Meningen, Liquorraum"},
            {"Gastrointestinaltrakt",       "Ösophagus, Magen, Dünn- und Dickdarm"},
            {"Hepatobiliäres System",       "Leber, Gallenwege, Gallenblase, Pankreas"},
            {"Knochen und Gelenke",         "Kortikalis, Spongiosa, Synovia, Gelenkkapseln"},
            {"Kardiovaskuläres System",     "Herz, Endokard, Myokard, Blutgefäße"},
            {"Urogenitaltrakt",             "Prostata, Hoden, Nebenhoden, Ovarien, Uterus"},
            {"Blutbahn / Hämatopoetisches System","Bakteriämie, Fungämie, KM-Infektionen"},
            {"Lymphatisches System",        "Lymphknoten, Milz, Thymus"},
            {"Auge",                        "Konjunktiva, Hornhaut, Glaskörper, Retina"},
            {"HNO",                         "Ohr (Otitis), Nase (Sinusitis), Rachen (Tonsillitis)"},
            {"Mund und Zähne",              "Parodontitis, Zahnapikalditis, Kieferosteomyelitis"},
            {"Wundinfektionen",             "Postoperative Wundinfektion, Dekubitus"},
            {"Fremdkörper-assoziiert",      "Katheter, Prothesen, Implantate, Shunts"},
            {"Systemisch / Multifokal",     "Sepsis, disseminierte Infektionen"},
            {"Immunsupprimierte Wirte",     "Transplantation, HIV, Neutropenie, onkologisch"},
    };

    private List<com.salk.aris_backend.datamanagement.internal.entity.System> insertSystems() {
        List<com.salk.aris_backend.datamanagement.internal.entity.System> existing = systemRepository.findAll();
        for (String[] d : SYSTEM_DATA) {
            boolean exists = existing.stream().anyMatch(s -> s.getName().equalsIgnoreCase(d[0]));
            if (!exists) {
                com.salk.aris_backend.datamanagement.internal.entity.System sys =
                        new com.salk.aris_backend.datamanagement.internal.entity.System();
                sys.setName(d[0]);
                sys.setComment(d[1]);
                systemRepository.save(sys);
            }
        }
        log.info("  Systems total: {}", systemRepository.count());
        return systemRepository.findAll();
    }

    // ===========================================================================
    // EventTypes  – ensure they exist (normally inserted by EventTypeDataInserter)
    // ===========================================================================

    private List<EventType> ensureEventTypes() {
        saveEventTypeIfMissing(1L, "Prophylaxe", "Fixed ID 1");
        saveEventTypeIfMissing(2L, "Therapie",   "Fixed ID 2");
        List<EventType> all = eventtypeRepository.findAll();
        if (all.isEmpty()) {
            throw new IllegalStateException(
                    "No EventTypes found even after ensureEventTypes() – check EventTypeDataInserter.");
        }
        return all;
    }

    private void saveEventTypeIfMissing(Long id, String name, String comment) {
        if (!eventtypeRepository.existsById(id)) {
            EventType et = new EventType();
            et.setId(id);
            et.setName(name);
            et.setComment(comment);
            eventtypeRepository.save(et);
            log.info("  Created missing EventType: {} (id={})", name, id);
        }
    }

    // ===========================================================================
    // Root Types  (20 entries)
    // ===========================================================================

    /** { name, comment, diagnosis, duration } */
    private static final String[][] ROOT_TYPE_DATA = {
            {"Atemwegsinfektionen",              "Infektionen der oberen und unteren Atemwege",        "Verschiedene Infektionsformen der Atemwege",                        "5–14 Tage"},
            {"Harnwegsinfektionen",              "HWI von unkompliziert bis Urosepsis",                "Unkomplizierte Zystitis bis komplizierte Pyelonephritis",            "3–14 Tage"},
            {"Haut- und Weichteilinfektionen",   "Erysipel, Phlegmone, Abszesse, nekrotisierend",      "Verschiedene Schweregrade der SSTI",                                "5–21 Tage"},
            {"ZNS-Infektionen",                  "Meningitis, Enzephalitis, Hirnabszess",              "Bakteriell, viral oder mykotisch bedingt",                          "10–21 Tage"},
            {"Intraabdominelle Infektionen",      "Peritonitis, Cholangitis, Abszesse",                "Polymikrobiell, Gramnegative + Anaerobier",                         "5–14 Tage"},
            {"Knochen- und Gelenkinfektionen",   "Osteomyelitis, Arthritis, Spondylodiszitis",         "Hämatogen oder postoperativ, oft S. aureus",                        "4–12 Wochen"},
            {"Kardiovaskuläre Infektionen",      "Endokarditis, Myokarditis, Perikarditis",            "Native Klappe, Prothese, ICD/Schrittmacher",                        "4–6 Wochen"},
            {"Sepsis und septischer Schock",     "Systemische Infektion mit Organdysfunktion",         "Sepsis-3-Kriterien erfüllt",                                        "7–14 Tage"},
            {"Opportunistische Infektionen",     "Bei Immunsuppression",                               "HIV, Transplantation, Chemotherapie, Biologika",                   "variabel"},
            {"Chirurgische Prophylaxe",         "Single-shot oder kurze Chirurgische Prophylaxe",    "Abhängig vom Eingriff und Risikofaktoren",                          "Single-shot bis 24 h"},
            {"Katheter- und Device-Infektionen", "CLABSI, CAUTI, Shunt-Infektion",                    "Biofilmbildende Erreger, oft CoNS oder S. aureus",                  "7–14 Tage"},
            {"Tropeninfektionskrankheiten",      "Importierte Infektionen aus Tropen/Subtropen",       "Malaria, Dengue, Typhus, Leishmaniose",                             "variabel"},
            {"Tuberkulose und Mykobakteriosen",  "M. tuberculosis, NTM",                               "Lungentuberkulose, extrapulmonale TB",                              "6–24 Monate"},
            {"Sexuell übertragbare Infektionen", "STI",                                                "Gonorrhoe, Chlamydien, Syphilis, HSV-2",                            "7–28 Tage"},
            {"Endogen reaktivierte Infektionen", "Latente Infektionen",                                "VZV-Reaktivierung, HSV-Reaktivierung, TB-Reaktivierung",            "7–21 Tage"},
            {"Virale Atemwegsinfektionen",       "Influenza, COVID-19, RSV",                           "Antivirale Therapie, supportiv",                                    "5–10 Tage"},
            {"Mykotische Infektionen",           "Candida, Aspergillus, Mukormykose",                  "Invasive Pilzinfektionen",                                          "4–12 Wochen"},
            {"Gastrointestinale Infektionen",    "Enteritis, Kolitis, C. difficile",                   "Virale oder bakterielle Gastroenteritis, C.-diff.-Kolitis",         "3–14 Tage"},
            {"Infektionen bei Neutropenie",      "Febrile Neutropenie, FUO",                           "Empirische Breitspektrumtherapie",                                  "bis Neutropenieende"},
            {"Endophthalmitis und Augeninfektionen","Konjunktivitis, Keratitis, Endophthalmitis",      "Bakteriell, viral oder mykotisch",                                  "7–42 Tage"},
    };

    private List<Type> insertRootTypes(List<EventType> eventTypes) {
        EventType prophylaxeET = eventTypes.stream()
                .filter(e -> e.getId() != null && e.getId() == 1L).findFirst()
                .orElse(eventTypes.isEmpty() ? null : eventTypes.getFirst());
        EventType therapieET = eventTypes.stream()
                .filter(e -> e.getId() != null && e.getId() == 2L).findFirst()
                .orElse(eventTypes.isEmpty() ? null : eventTypes.getFirst());

        List<Type> existing = typeRepository.findAll();
        for (String[] d : ROOT_TYPE_DATA) {
            boolean exists = existing.stream()
                    .anyMatch(t -> t.getName().equalsIgnoreCase(d[0]) && t.getParentType() == null);
            if (!exists) {
                Type type = new Type();
                type.setName(d[0]);
                type.setComment(d[1]);
                type.setDiagnosis(d[2]);
                type.setDuration(d[3]);
                // "Chirurgische Prophylaxe" → EventType 1 (Prophylaxe)
                boolean isProphylaxe = d[0].toLowerCase().contains("prophylaxe");
                type.setEventType(isProphylaxe ? prophylaxeET : therapieET);
                typeRepository.save(type);
            }
        }
        log.info("  Root Types total: {}", typeRepository.findAll().stream().filter(t -> t.getParentType() == null).count());
        return typeRepository.findAll().stream().filter(t -> t.getParentType() == null).toList();
    }

    // ===========================================================================
    // Child Types  (~140 entries across 20 root types)
    // ===========================================================================

    private record ChildDef(String parentName, String name, String comment, String diagnosis, String duration) {}

    private static final ChildDef[] CHILD_DEFS = {
            // ---- Atemwegsinfektionen ----
            new ChildDef("Atemwegsinfektionen",          "Ambulant erworbene Pneumonie (CAP)",         "Häufigste Atemwegsinfektion ambulanter Bereich",     "Lobärpneumonie, interstitiell, atypisch",          "5–7 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Nosokomial erworbene Pneumonie (HAP)",        "Beatmungsassoziiert (VAP) oder nicht",                "HAP/VAP – gramneg. Erreger, MRSA",                "7–14 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Aspiration und Aspirationspneumonie",         "Anaerobier + Gramnegative",                          "Lobus inferior bds.",                             "7–14 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Akute Bronchitis",                           "Meist viral, kein Antibiotikum nötig",               "Bronchitis acuta",                                "5–7 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Akute Exazerbation COPD (AECOPD)",           "COPD-Patient mit Infekttrigger",                     "Purulente Exazerbation",                          "5–7 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Lungenabszess",                              "Nekrotisierende Pneumonie / Aspiration",              "Abszesspneumonie, anaerob",                       "4–6 Wochen"),
            new ChildDef("Atemwegsinfektionen",          "Empyema thoracis",                           "Parapneumonischer Erguss infiziert",                  "Exsudativer Pleuraerguss, pH < 7,2",              "4–6 Wochen"),
            new ChildDef("Atemwegsinfektionen",          "Akute Sinusitis",                            "Meist viral, bakteriell wenn > 10 Tage",             "Kieferhöhle, Ethmoid, Stirnhöhle",               "5–7 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Akute Tonsillitis / Streptokokken-Angina",   "Streptococcus pyogenes",                              "GABHS-Pharyngitis, Peritonsillarabszess",         "10 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Keuchhusten (Pertussis)",                    "Bordetella pertussis",                                "3 Stadien: Katarrh → Paroxysmal → Rekonvaleszenz","14–21 Tage"),
            // ---- Harnwegsinfektionen ----
            new ChildDef("Harnwegsinfektionen",          "Unkomplizierte Zystitis (Frau)",             "Häufigste Indikation für Antibiotika",                "E. coli >80%, Staphylococcus saprophyticus",      "3–5 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Komplizierte Zystitis",                      "Katheter, Anatomische Anomalie, DM, Schwangerschaft", "Polymikrobiell, resistente Erreger möglich",      "7–14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Akute unkomplizierte Pyelonephritis",        "Obere Harnwegsinfektion",                             "Fieber, Flankenschmerz, CRP erhöht",              "7–14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Komplizierte Pyelonephritis",                "Mit Obstruktion oder Anomalie",                       "CT: Nierenstein, Hydronephrose",                  "14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Katheter-assoziierte HWI (CAUTI)",           "ICU-relevant, Biofilm auf Katheter",                  "> 103 KBE/ml mit Symptomen",                     "7–14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Urosepsis",                                  "Sepsis ausgehend von den Harnwegen",                  "qSOFA ≥ 2, HWI-Fokus",                           "14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Prostatitis (akut bakteriell)",               "Häufig E. coli, Enterococcus",                       "Fieber, perinealer Schmerz, PSA erhöht",          "4–6 Wochen"),
            new ChildDef("Harnwegsinfektionen",          "Epididymo-Orchitis",                         "< 35 J: STI; > 35 J: gramneg. Enterobakt.",          "Hodenschmerz, Schwellung, Fieber",                "10–14 Tage"),
            // ---- Haut- und Weichteilinfektionen ----
            new ChildDef("Haut- und Weichteilinfektionen","Erysipel",                                  "Betahämolysierende Streptokokken, Gruppe A",          "Scharf begrenzte, schmerzhafte Rötung",           "10–14 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Phlegmone (Cellulitis)",                    "Tiefe Haut- und Weichgewebsinfektion",                "Flächige Rötung, keine scharfe Grenze",           "10–14 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Hautabszess",                               "Abgekapselter Eiter, Inzision nötig",                 "Fluktuation, Erregerspektrum: S. aureus (MSSA)",  "3–5 Tage nach I+D"),
            new ChildDef("Haut- und Weichteilinfektionen","Nekrotisierende Fasziitis Typ I",            "Polymikrobiell, Anaerobier + GNB",                   "Diabetischer Fuß, postoperativ",                  "14–21 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Nekrotisierende Fasziitis Typ II",           "Monomikrobiell, S. pyogenes",                        "Rapidly progressive NSTI",                        "14–21 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Diabetischer Fuß (DFS)",                    "Wagner Klassifikation 0–5",                           "Polymikrobiell, oft MDR",                         "2–4 Wochen"),
            new ChildDef("Haut- und Weichteilinfektionen","Postoperative Wundinfektion (SSI)",          "Superfizial, tief, organ-/raumgreifend",              "CDC-Kriterien",                                   "5–14 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Dekubitusinfektionen",                      "Stadium III/IV mit Infektion",                        "Polymikrobiell",                                  "2–4 Wochen"),
            new ChildDef("Haut- und Weichteilinfektionen","Bisswunden (Tier/Mensch)",                   "Pasteurella, Capnocytophaga, oral-Erreger",           "Tierbiss vs. Menschenbiss",                       "5–7 Tage"),
            // ---- ZNS-Infektionen ----
            new ChildDef("ZNS-Infektionen",              "Bakterielle Meningitis",                     "Lebensbedrohlich, Soforttherapie",                    "S. pneumoniae, N. meningitidis, L. monocytogenes","14–21 Tage"),
            new ChildDef("ZNS-Infektionen",              "Virale Meningoenzephalitis (HSV)",            "HSV häufigster Erreger der Enzephalitis",             "Fieber, Bewusstseinsminderung, MRT pathol.",      "14–21 Tage"),
            new ChildDef("ZNS-Infektionen",              "Bakterieller Hirnabszess",                   "Mischinfektionen, oft Streptokokken + Anaerobier",    "Ring-enhancing lesion, Abszesskapsel",            "4–8 Wochen"),
            new ChildDef("ZNS-Infektionen",              "Shunt-Infektion (VP/VA-Shunt)",              "Biofilmbildende Erreger, CoNS, S. aureus",            "Fieber, Liquorpleozytose",                        "10–14 Tage"),
            new ChildDef("ZNS-Infektionen",              "Epiduraler Abszess",                         "S. aureus dominant",                                  "Rückenschmerz, neurologische Ausfälle",           "4–8 Wochen"),
            new ChildDef("ZNS-Infektionen",              "Cryptococcus-Meningoenzephalitis",           "HIV < 100 CD4-Zellen/µl",                             "India-Ink positiv, Kryptokokken-Ag im Liquor",   "10–14 Wochen"),
            new ChildDef("ZNS-Infektionen",              "Tuberkulöse Meningitis",                     "Subakuter Verlauf, Bazillenzahl gering",              "Lymphozytäre Pleozytose, ZN-Färbung",             "6–12 Monate"),
            new ChildDef("ZNS-Infektionen",              "ZNS-Toxoplasmose",                           "Toxoplasma gondii, CD4 < 100",                        "Multiple Ring-Lesions im MRT",                    "6 Wochen akut"),
            // ---- Intraabdominelle Infektionen ----
            new ChildDef("Intraabdominelle Infektionen", "Spontane bakterielle Peritonitis (SBP)",     "Komplikation der Leberzirrhose",                      "PMN > 250/µl im Aszites",                        "5–7 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Sekundäre Peritonitis",                      "Perforation Hohlorgane",                              "Akutes Abdomen, Peritonismus",                    "5–10 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Akute Cholangitis",                          "Cholestase + Infektion",                              "Charcot-Trias: Fieber, Ikterus, Schmerz",        "5–7 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Akute Cholezystitis",                        "Gallenblasenentzündung",                              "Tokyo Guidelines Grad I–III",                    "3–7 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Infizierte Pankreatitis",                    "Pankreasnekrose > 30% plus Infekt",                   "CT-gestützte Punktion für Erregernachweis",       "variabel"),
            new ChildDef("Intraabdominelle Infektionen", "Divertikulitis (kompliziert)",               "Perforation, Abszess, Fistel",                        "Hinchey-Klassifikation III/IV",                  "7–10 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Leberabszess",                               "Pyogen (Enterobakt.) oder Amöbe",                    "Fieber, RUQ-Schmerz, erhöhte Leber-Enzyme",      "4–6 Wochen"),
            new ChildDef("Intraabdominelle Infektionen", "Clostridium-difficile-Kolitis",              "CDAD – Antibiotika-assoziiert",                       "Toxin A/B positiv, Pseudomembranen",              "10 Tage"),
            // ---- Knochen- und Gelenkinfektionen ----
            new ChildDef("Knochen- und Gelenkinfektionen","Akute hämatogene Osteomyelitis",            "Kinder/Erwachsene, häufig S. aureus",                 "Knochenmarkinfiltration, MRT diagnostisch",       "4–6 Wochen"),
            new ChildDef("Knochen- und Gelenkinfektionen","Chronische Osteomyelitis",                  "Sequester, Fistel, Sinus formation",                  "CT/MRI, Knochenbiopsie nötig",                   "3–6 Monate"),
            new ChildDef("Knochen- und Gelenkinfektionen","Prothesen-assoziierte Gelenkinfektion (frühzeitig)","< 3 Monate nach OP",                         "Virulente Erreger (S. aureus)",                   "3 Monate"),
            new ChildDef("Knochen- und Gelenkinfektionen","Prothesen-assoziierte Gelenkinfektion (spät)","≥ 3 Monate nach OP",                              "CoNS, Biofilm-abhängig",                          "3–6 Monate"),
            new ChildDef("Knochen- und Gelenkinfektionen","Spondylodiszitis",                          "Wirbelkörperinfektion, oft hämatogen",                "MRT: Knochenödem, Diskusinfektion",               "6–12 Wochen"),
            new ChildDef("Knochen- und Gelenkinfektionen","Septische Arthritis (native Gelenke)",      "S. aureus > 50% aller Fälle",                        "Leukozytose im Gelenkpunktat > 50.000/µl",       "4–6 Wochen"),
            // ---- Kardiovaskuläre Infektionen ----
            new ChildDef("Kardiovaskuläre Infektionen",  "Infektiöse Endokarditis (native Klappe)",    "Streptokokken, Staphylokokken, Enterokokken",         "Duke-Kriterien: major/minor",                    "4–6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Prothesenendokarditis (früh < 1 Jahr)",      "Koagulase-neg. Staphylokokken, S. aureus",           "Hohes Mortalitätsrisiko, OP-Indikation prüfen",  "6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Prothesenendokarditis (spät ≥ 1 Jahr)",      "Streptokokken, ähnlich nativer Klappe",              "Duke-Kriterien angepasst",                        "6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Schrittmacher/ICD-Infektion",               "CoNS, S. aureus, Biofilm",                            "Tascheninfektion vs. Elektrodeninfektion",        "6 Wochen nach Explantation"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Infektiöse Myokarditis",                     "Viral (Coxsackie B), bakteriell selten",              "Troponin-Anstieg, EKG-Veränderungen",            "supportiv"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Septische Thrombophlebitis",                "Katheter-assoziiert oder suppurativ",                  "Vena-cava-Thrombus + Infektion",                 "4–6 Wochen"),
            // ---- Sepsis ----
            new ChildDef("Sepsis und septischer Schock", "Sepsis (unbekannter Fokus)",                 "Empirische Breitspektrumtherapie",                    "Sepsis-3: Organversagen",                        "7–14 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Septischer Schock",                          "Vasopressoren erforderlich, Lactat > 2 mmol/l",      "Mortalität 40–50%",                               "7–14 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Katheter-assoziierte Blutbahninfektion (CRBSI)","ZVK, Port-Infektion",                             "CoNS oder S. aureus",                             "7–14 Tage (S. aureus 4–6 Wo.)"),
            new ChildDef("Sepsis und septischer Schock", "Candidämie / invasive Candida-Infektion",   "Candida albicans / non-albicans",                     "Blutkultur: Candida spp.",                       "14 Tage nach letzter positiver BK"),
            new ChildDef("Sepsis und septischer Schock", "Neonatalem Sepsis (GBS)",                   "Streptococcus agalactiae, E. coli",                   "Early onset < 7 Tage, late onset",                "10–14 Tage"),
            // ---- Opportunistische Infektionen ----
            new ChildDef("Opportunistische Infektionen", "Pneumocystis-Pneumonie (PCP)",               "Pneumocystis jirovecii, CD4 < 200",                   "Interstitielle Pneumonie, LDH erhöht",            "21 Tage"),
            new ChildDef("Opportunistische Infektionen", "CMV-Erkrankung (Kolitis / Pneumonitis)",     "CMV-DNAmie + Organbeteiligung",                      "Transplantation, HIV",                            "14–21 Tage"),
            new ChildDef("Opportunistische Infektionen", "Invasive Aspergillose (IPA)",                "Aspergillus fumigatus, Neutropenie",                  "CT: Halo-Zeichen, Galactomannan pos.",            "6–12 Wochen"),
            new ChildDef("Opportunistische Infektionen", "Mukormykose",                               "Rhizopus/Mucor, Diabetiker/Neutropenie",               "Rhinozerebrale, pulmonale Form",                  "variabel"),
            new ChildDef("Opportunistische Infektionen", "Toxoplasmose (zerebral)",                    "Toxoplasma gondii, AIDS",                             "Ring-enhancing MRI-Läsionen",                    "6 Wochen (Akut)"),
            new ChildDef("Opportunistische Infektionen", "Atypische Mykobakteriose (NTM)",             "M. avium-intracellulare, CD4 < 50",                   "MAC-Infektion, disseminiert",                    "lebensbegleitend"),
            // ---- Chirurgische Prophylaxe ----
            new ChildDef("Chirurgische Prophylaxe",     "Herzchirurgie (Mediansternotomie)",           "S. aureus, CoNS",                                    "Single-shot, Wiederholung nach 4 h",             "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "Abdominalchirurgie (Dickdarm)",               "Gramneg. + Anaerobier",                              "Darmoperation",                                   "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "Orthopädische Gelenkersatz-OP",              "S. aureus, CoNS",                                    "Hüft-/Knieprothese",                              "Single-shot bis 24 h"),
            new ChildDef("Chirurgische Prophylaxe",     "Neurochirurgie (Kraniotomie)",               "S. aureus, CoNS",                                    "Gehirn-OP",                                       "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "Gynäkologie / Sectio caesarea",              "GBS, Gramneg.",                                       "Kaiserschnitt",                                   "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "Urologie (transurethrale Eingriffe)",         "Gramneg. Enterobakt.",                                "TUR-P, TUR-B",                                    "Single-shot"),
            // ---- Katheter-/Device-Infektionen ----
            new ChildDef("Katheter- und Device-Infektionen","Zentralvenöser Katheter (CRBSI)",          "CoNS, S. aureus, Candida",                           "Blutkultur positiv, Fieberanstieg",              "7–14 Tage"),
            new ChildDef("Katheter- und Device-Infektionen","Implantierter Port-Infektion",              "CoNS, S. aureus",                                    "Lokale Entzündung oder Sepsis",                   "7–14 Tage"),
            new ChildDef("Katheter- und Device-Infektionen","Dialyse-Katheter-Infektion",               "S. aureus, CoNS",                                    "Tunnel- oder Exit-site-Infektion",                "4–6 Wochen"),
            new ChildDef("Katheter- und Device-Infektionen","Peritonealdialyse-Peritonitis",             "CoNS, S. aureus, gramneg.",                          "Trübes Dialysat, PMN > 100/µl",                  "14 Tage"),
            // ---- Tropeninfektionskrankheiten ----
            new ChildDef("Tropeninfektionskrankheiten",  "Malaria tropica (P. falciparum)",             "Lebensgefährlich, Notfall",                           "Dicker Tropfen, Malaria-Schnelltest pos.",        "3 Tage (Artemisinin)"),
            new ChildDef("Tropeninfektionskrankheiten",  "Malaria tertiana (P. vivax/ovale)",           "Hypnozoiten-Reaktivierung möglich",                  "Primaquinbehandlung nach Akuttherapie",           "3 Tage + Primaquin"),
            new ChildDef("Tropeninfektionskrankheiten",  "Typhus abdominalis",                         "Salmonella typhi",                                    "Stufenförmiges Fieber, Roseolen",                "7–14 Tage"),
            new ChildDef("Tropeninfektionskrankheiten",  "Dengue-Fieber",                              "Aedes-Mücke, 4 Serotypen",                            "Thrombozytopenie, Dengue NS1-Ag pos.",            "supportiv"),
            // ---- Tuberkulose ----
            new ChildDef("Tuberkulose und Mykobakteriosen","Pulmonale Tuberkulose (aktiv)",             "M. tuberculosis, PCR/Kultur",                         "AFB-Ausstrich, Tuberkulin-Test, IGRA",           "6 Monate (2HRZE/4HR)"),
            new ChildDef("Tuberkulose und Mykobakteriosen","Extrapulmonale Tuberkulose",                "Lymphknoten, Pleura, Gelenke, ZNS",                   "Biopsie + Kultur",                               "6–12 Monate"),
            new ChildDef("Tuberkulose und Mykobakteriosen","Multiresistente Tuberkulose (MDR-TB)",      "INH- und Rifampicin-resistent",                       "DST, Genmutation (Xpert MTB/RIF)",               "18–24 Monate"),
            // ---- STI ----
            new ChildDef("Sexuell übertragbare Infektionen","Gonorrhoe (Neisseria gonorrhoeae)",         "Häufig dual mit Chlamydien",                          "Urethritis, Zervizitis, PID",                    "Einmaldosis"),
            new ChildDef("Sexuell übertragbare Infektionen","Chlamydieninfektion (C. trachomatis)",     "Häufigste bakterielle STI",                           "Urethritis, Epididymitis, PID, reaktive Arthritis","7–10 Tage"),
            new ChildDef("Sexuell übertragbare Infektionen","Syphilis (Treponema pallidum) – Primär",   "Stadium I: Ulcus durum",                             "TPHA/TPPA pos.",                                  "Einmaldosis Penicillin G"),
            new ChildDef("Sexuell übertragbare Infektionen","Syphilis – Sekundär/tertiär",              "Stadium II/III: Neurosyphilis",                       "VDRL, FTA-abs",                                  "14–21 Tage"),
            // ---- Endogen reaktiviert ----
            new ChildDef("Endogen reaktivierte Infektionen","Herpes-zoster-Reaktivierung",              "VZV-Reaktivierung, Ganglion dorsale",                 "Dermatom-gebundenes Exanthem",                   "7 Tage"),
            new ChildDef("Endogen reaktivierte Infektionen","Orolabiale Herpes-simplex-Reaktivierung",  "HSV-1",                                               "Vesikeln perioral, Trigeminusganglion",           "5 Tage"),
            new ChildDef("Endogen reaktivierte Infektionen","Genitale Herpes-simplex-Reaktivierung",    "HSV-2",                                               "Genitale Vesikeln, Rekurrenz",                   "5 Tage"),
            // ---- Virale Atemwegsinfektionen ----
            new ChildDef("Virale Atemwegsinfektionen",   "Influenza A (saisonal)",                      "Influenza A H1N1/H3N2",                               "Schnelltest pos., PCR-Bestätigung",              "5 Tage Oseltamivir"),
            new ChildDef("Virale Atemwegsinfektionen",   "Influenza B (saisonal)",                      "Yamagata/Victoria-Linie",                             "Klinisch ähnlich wie Influenza A",                "5 Tage Oseltamivir"),
            new ChildDef("Virale Atemwegsinfektionen",   "COVID-19 (SARS-CoV-2)",                       "Milde bis kritische Erkrankung",                      "Antigen/PCR-Nachweis",                           "5 Tage Remdesivir/Nirmatrelvir"),
            new ChildDef("Virale Atemwegsinfektionen",   "RSV-Infektion (Erwachsene)",                  "Besonders ältere/immunsupprimierte Patienten",        "Bronchiolitis, Pneumonie",                       "supportiv"),
            // ---- Mykotische Infektionen ----
            new ChildDef("Mykotische Infektionen",       "Invasive Candidiasis (Candidämie)",           "Candida albicans häufigster Erreger",                 "Blutkultur + Candida",                           "14 Tage nach letzter pos. BK"),
            new ChildDef("Mykotische Infektionen",       "Chronische disseminierte Candidose (CDC)",    "Hepatolienale Candidose bei Neutropenie",             "CT: Bull's-eye-Läsionen Leber/Milz",             "Wochen bis Monate"),
            new ChildDef("Mykotische Infektionen",       "Invasive pulmonale Aspergillose (IPA)",       "Aspergillus fumigatus, Galactomannan",                "CT: Halo-Zeichen, air-crescent sign",            "6–12 Wochen"),
            new ChildDef("Mykotische Infektionen",       "Pulmonale Mukormykose",                       "Schnell progredient, angioinvasiv",                   "Lungenarterien-Invasion",                        "variabel, mind. 12 Wochen"),
            // ---- Gastrointestinale Infektionen ----
            new ChildDef("Gastrointestinale Infektionen","Akute bakterielle Gastroenteritis",           "Salmonellen, Campylobacter, Shigella",                "Durchfall, Erbrechen, Fieber",                   "meist selbstlimitierend"),
            new ChildDef("Gastrointestinale Infektionen","C.-difficile-assoziierter Durchfall (CDAD)", "Antibiotika-assoziiert",                              "Toxin A/B pos., Pseudomembranen",                "10 Tage (Vancomycin p.o.)"),
            new ChildDef("Gastrointestinale Infektionen","Traveller's Diarrhea (Reisedurchfall)",       "ETEC häufigster Erreger",                             "Osmotischer Durchfall, Ausland",                 "1–3 Tage"),
            // ---- Infektionen bei Neutropenie ----
            new ChildDef("Infektionen bei Neutropenie",  "Febrile Neutropenie (FUO)",                   "Keine Fokus nachweisbar",                             "MASCC-Score, Niedrig- vs. Hochrisikopatient",    "bis Entfieberung + Granulozytenerholung"),
            new ChildDef("Infektionen bei Neutropenie",  "Infektionsbedingte Mukositis",                "Herpes, Candida, Bakterien",                          "WHO-Grad III/IV",                                "7–14 Tage"),
            new ChildDef("Infektionen bei Neutropenie",  "Typhilitis (neutropenische Kolitis)",          "Polymikrobiell, Kolon/Zäkum betroffen",               "CT: Kolonwandverdickung",                        "7–14 Tage"),
            // ---- Augeninfektionen ----
            new ChildDef("Endophthalmitis und Augeninfektionen","Bakterielle Endophthalmitis",          "Postoperativ oder traumatisch",                       "Visusverlust, Hypopyon",                         "14 Tage (intravitreal)"),
            new ChildDef("Endophthalmitis und Augeninfektionen","Akute bakterielle Konjunktivitis",     "S. aureus, H. influenzae, Pneumokokken",              "Purulentes Sekret, Chemosis",                    "5–7 Tage topisch"),
            new ChildDef("Endophthalmitis und Augeninfektionen","Herpetische Keratitis",               "HSV-1",                                               "Dendritic ulcer, Fluorescein positiv",           "14–21 Tage"),

            // ---- Atemwegsinfektionen (additional) ----
            new ChildDef("Atemwegsinfektionen",          "Otitis media acuta",                         "S. pneumoniae, H. influenzae, M. catarrhalis",        "Otalgie, Trommelfellbefund pathologisch",         "5–7 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Chronische Otitis media",                    "P. aeruginosa, S. aureus, Anaerobier",                "Trommelfellperforation, Sekretion > 3 Monate",   "4–6 Wochen"),
            new ChildDef("Atemwegsinfektionen",          "Mastoiditis",                                "S. pneumoniae, S. pyogenes, S. aureus",               "Rötung, Schwellung über Mastoid, CT-Befund",     "4–6 Wochen"),
            new ChildDef("Atemwegsinfektionen",          "Epiglottitis",                               "H. influenzae Typ b, S. pyogenes",                    "Notfall, Stridor, Dysphagie, Kieferklemme",      "10–14 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Krupp-Syndrom (virale Laryngotracheitis)",   "Parainfluenza-Virus",                                 "Bellender Husten, inspiratorischer Stridor",     "supportiv"),
            new ChildDef("Atemwegsinfektionen",          "Bronchiolitis",                              "RSV, hMPV, Rhinovirus",                               "Kinder < 2 Jahre, Obstruktion",                  "supportiv"),
            new ChildDef("Atemwegsinfektionen",          "Legionellen-Pneumonie",                      "Legionella pneumophila Serogruppe 1",                 "Urin-Antigen pos., kein Gramfärbenanstrich",     "7–14 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Pneumocystis-Pneumonie (leicht)",            "PCP bei CD4 200–350",                                 "Subakuter Verlauf, Belastungsdyspnoe",           "21 Tage"),
            new ChildDef("Atemwegsinfektionen",          "Rhinitis und Nasopharyngitis",               "Rhinovirus, Coronavirus, RSV",                        "Common Cold",                                    "supportiv"),
            new ChildDef("Atemwegsinfektionen",          "Influenzabedingte Pneumonie",                "Influenza A/B + Superinfektion",                      "Rapid Influenza Test pos., Röntgen-Infiltrat",   "5–10 Tage"),

            // ---- Harnwegsinfektionen (additional) ----
            new ChildDef("Harnwegsinfektionen",          "Asymptomatische Bakteriurie (Schwangerschaft)","Behandlungsbedürftig in der Schwangerschaft",        "Keimzahl > 105 KBE/ml ohne Symptome",            "5–7 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Urethritis (nicht-gonokokkal)",              "Chlamydia trachomatis, Ureaplasma urealyticum",       "Brennen beim Wasserlassen, Ausfluss",             "7 Tage Azithromycin"),
            new ChildDef("Harnwegsinfektionen",          "Pyelonephritis in der Schwangerschaft",      "E. coli, Klebsiella",                                 "Fieber, CRP > 50, Flankenschmerz",               "10–14 Tage"),
            new ChildDef("Harnwegsinfektionen",          "Rezidivierende HWI",                         "≥ 3 Episoden/Jahr oder ≥ 2 in 6 Monaten",            "Antibiotikaprophylaxe nach Kultur",              "Langzeitprophylaxe"),
            new ChildDef("Harnwegsinfektionen",          "HWI durch ESBL-Bildner",                     "E. coli ESBL+, Klebsiella ESBL+",                    "Screening, Kultur mit Empfindlichkeitstest",     "7–14 Tage"),

            // ---- Haut- und Weichteilinfektionen (additional) ----
            new ChildDef("Haut- und Weichteilinfektionen","Impetigo contagiosa",                       "S. aureus, S. pyogenes",                              "Kinder, honigfarbene Krusten",                   "5–7 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Follikulitis und Furunkel",                 "S. aureus (MSSA/MRSA)",                               "Haarfollikel betroffen",                         "5–7 Tage / I+D"),
            new ChildDef("Haut- und Weichteilinfektionen","Karbunkel",                                 "S. aureus, oft MRSA",                                 "Konfluierende Furunkel, tiefe Infektion",        "10–14 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Hidradenitis suppurativa (infiziert)",       "Polymikrobiell, Anaerobier",                          "Axilla, Leiste, chronisch rezidivierend",        "variabel"),
            new ChildDef("Haut- und Weichteilinfektionen","Paronychia (Nagelfalzinfektion)",            "S. aureus, Candida",                                  "Akut oder chronisch",                            "5–7 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Lymphangitis",                              "S. pyogenes, S. aureus",                              "Roter Streifen entlang Lymphbahn, Fieber",       "10–14 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Fournier-Gangrän",                          "Polymikrobiell, genital/perineal",                    "Nekrotisierende Fasziitis des Perineum",         "14–28 Tage"),
            new ChildDef("Haut- und Weichteilinfektionen","Infizierte Verbrennungswunde",              "P. aeruginosa, S. aureus, Candida",                   "Verbrennungsgrad IIb/III, > 20% KOF",            "variabel"),
            new ChildDef("Haut- und Weichteilinfektionen","Tinea pedis (superinfiziert)",              "Dermatophyten + S. aureus/Streptokokken",             "Interdigitale Mazeration, Hautrisse",             "2–4 Wochen"),

            // ---- ZNS-Infektionen (additional) ----
            new ChildDef("ZNS-Infektionen",              "Listeriose-Meningitis",                      "Listeria monocytogenes, ältere Patienten",             "Mischpleozytose, grampositive Stäbchen",         "14–21 Tage"),
            new ChildDef("ZNS-Infektionen",              "Neuroborreliose",                             "Borrelia burgdorferi, Zeckenbiss",                    "Radikulopathie, Fazialisparese, Meningitis",     "14–28 Tage"),
            new ChildDef("ZNS-Infektionen",              "FSME-Meningoenzephalitis",                   "FSME-Virus, biphasischer Verlauf",                    "Grippeähnliche Phase, dann ZNS-Phase",           "supportiv"),
            new ChildDef("ZNS-Infektionen",              "Subdurales Empyem",                          "Streptokokken, S. aureus, Gramneg.",                  "Sinusitis-Komplikation, neurolog. Ausfälle",     "4–8 Wochen"),
            new ChildDef("ZNS-Infektionen",              "CMV-Enzephalitis (Immunsupprimiert)",         "CMV-DNAmie, CD4 < 50",                                "Periventrikuläre Läsionen im MRT",               "14–21 Tage"),
            new ChildDef("ZNS-Infektionen",              "Progressive multifokale Leukenzephalopathie","JC-Virus, CD4 < 200",                                 "Weiße Substanz Läsionen, keine Entzündung",      "Reduktion Immunsuppression"),

            // ---- Intraabdominelle Infektionen (additional) ----
            new ChildDef("Intraabdominelle Infektionen", "Appendizitis (perforiert)",                  "Polymikrobiell, Anaerobier + Gramneg.",               "Peritonitis durch Perforation",                  "5–7 Tage postoperativ"),
            new ChildDef("Intraabdominelle Infektionen", "Milzabszess",                                "S. aureus, Streptokokken, Salmonellen",               "Fieber, linksseitiger Oberbauchschmerz",          "4–6 Wochen"),
            new ChildDef("Intraabdominelle Infektionen", "Appendizitis (unkompliziert)",               "Antibiotikatherapie möglich",                         "CT: Appendixdurchmesser > 6 mm",                 "3–5 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Spontane fungale Peritonitis",               "Candida spp., Transplantation/ICU",                   "Abdominaler Schmerz, trüber Aszites",            "14–21 Tage"),
            new ChildDef("Intraabdominelle Infektionen", "Enterokolitis (Salmonellen)",                "Salmonella non-typhi",                                 "Selbstlimitierend, Antibiotika bei Risiko",      "5–7 Tage (nur bei Risiko)"),
            new ChildDef("Intraabdominelle Infektionen", "Enterokolitis (Campylobacter)",              "Campylobacter jejuni",                                 "Blutige Diarrhö, Reiseanamnese",                 "5 Tage (bei schw. Verlauf)"),
            new ChildDef("Intraabdominelle Infektionen", "Shigellose (bakterielle Ruhr)",              "Shigella dysenteriae/sonnei/flexneri",                 "Blutige Diarrhö, Tenesmen",                      "3–5 Tage"),

            // ---- Knochen- und Gelenkinfektionen (additional) ----
            new ChildDef("Knochen- und Gelenkinfektionen","Reaktive Arthritis (post-infektiös)",       "Chlamydien, Salmonellen, Yersinia",                   "HLA-B27 pos., sterile Gelenkentzündung",         "2–4 Wochen"),
            new ChildDef("Knochen- und Gelenkinfektionen","Tuberkulöse Arthritis / Spondylitis",       "M. tuberculosis",                                     "Pott-Krankheit, langsamer Verlauf",              "6–12 Monate"),
            new ChildDef("Knochen- und Gelenkinfektionen","Bursitis septica",                          "S. aureus dominant",                                  "Bursa präpatellar oder olekranon",               "10–14 Tage"),
            new ChildDef("Knochen- und Gelenkinfektionen","Infiziertes Knochenimplantat",              "S. aureus, CoNS, Gramneg.",                            "Postoperativ, Biofilm auf Implantat",            "variabel, implantatabhängig"),
            new ChildDef("Knochen- und Gelenkinfektionen","Lyme-Arthritis",                           "Borrelia burgdorferi",                                 "Mono-/Oligoarthritis großer Gelenke",            "28 Tage p.o."),

            // ---- Kardiovaskuläre Infektionen (additional) ----
            new ChildDef("Kardiovaskuläre Infektionen",  "Infektiöse Endokarditis (TAVI-Klappe)",     "S. aureus, Enterokokken, Streptokokken",              "Klinisch wie Prothesenendokarditis",              "6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Perikarditis (bakteriell)",                  "S. aureus, S. pneumoniae, M. tuberculosis",           "Perikardreiben, ST-Hebung diffus",               "4–6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Infektiöse Aortitis",                        "S. aureus, Salmonellen, Mykobakteriosen",             "Mycotisches Aneurysma",                          "6 Wochen"),
            new ChildDef("Kardiovaskuläre Infektionen",  "Vaskuläre Prothesen-Infektion",              "S. aureus, CoNS, Gramneg.",                           "Fieber, Schmerzen, Ödem über Prothese",          "4–6 Wochen"),

            // ---- Sepsis (additional) ----
            new ChildDef("Sepsis und septischer Schock", "Urosepsis (ausführlicher Algorithmus)",      "E. coli, Klebsiella, Enterococcus",                   "Fokus HWI, Sepsis-3",                            "10–14 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Biliäre Sepsis",                             "Gramneg. Enterobakt., Enterococcus",                  "Charcot-Trias plus Schock",                      "7–10 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Pneumogene Sepsis",                          "S. pneumoniae, Klebsiella, S. aureus",                "Septische Pneumonie",                            "10–14 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Sepsis nach Darmeingriff",                   "Polymikrobiell, B. fragilis, E. coli",                "Postoperative Anastomoseninsuffizienz",           "10–14 Tage"),
            new ChildDef("Sepsis und septischer Schock", "Staphylokokken-Bakteriämie (S. aureus)",     "S. aureus, komplizierte Bacteriämie",                 "Endokarditis-Ausschluss durch TEE pflicht",      "14 Tage unkompliziert"),

            // ---- Opportunistische Infektionen (additional) ----
            new ChildDef("Opportunistische Infektionen", "Herpes-zoster (generalisiert)",              "VZV, CD4 < 100",                                      "Disseminierter Zoster > 3 Dermatome",            "7–14 Tage"),
            new ChildDef("Opportunistische Infektionen", "Orale Candidiasis",                          "Candida albicans, Mundsoor",                          "Weißliche Beläge, Erythem",                      "7–14 Tage"),
            new ChildDef("Opportunistische Infektionen", "Ösophageale Candidiasis",                    "Candida albicans/tropicalis",                         "Schluckbeschwerden, AIDS-definierend",           "14–21 Tage"),
            new ChildDef("Opportunistische Infektionen", "Histoplasmose (disseminiert)",               "Histoplasma capsulatum, Endemiegebiet",               "Fieber, Hepatosplenomegalie, Panzytopenie",      "12 Wochen"),
            new ChildDef("Opportunistische Infektionen", "Kryptosporidiose",                           "Cryptosporidium parvum, CD4 < 100",                   "Profuse wässrige Diarrhö",                       "ART-Beginn zentral"),

            // ---- Chirurgische Prophylaxe (additional) ----
            new ChildDef("Chirurgische Prophylaxe",     "Vaskuläre Chirurgie (Aorteneingriff)",        "S. aureus, CoNS, Gramneg.",                           "Großgefäßchirurgie, Bypass-Anlage",              "Single-shot bis 24 h"),
            new ChildDef("Chirurgische Prophylaxe",     "Transplantationschirurgie (Niere)",           "Gramneg., Enterococcus, CMV-Prophylaxe",             "Lebend- oder Leichenspende",                      "Single-shot + 24 h"),
            new ChildDef("Chirurgische Prophylaxe",     "Endoskopische retrograde Cholangiopankreatikographie (ERCP)","Gramneg.",                             "Bei Gallenwegsobstruktion",                      "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "HNO-Eingriffe (Tonsillektomie, Septumplastik)","S. aureus, Oralflora",                              "Blutungs- und Infektionsprophylaxe",              "Single-shot"),
            new ChildDef("Chirurgische Prophylaxe",     "Brustchirurgie / Mastektomie",               "S. aureus, CoNS",                                    "Implantateinlage möglich",                       "Single-shot bis 24 h"),

            // ---- Katheter-/Device-Infektionen (additional) ----
            new ChildDef("Katheter- und Device-Infektionen","Liquordrainage-Infektion",               "CoNS, S. aureus, Gramneg.",                            "EVD- oder LP-Shunt-Infektion",                   "10–14 Tage"),
            new ChildDef("Katheter- und Device-Infektionen","LVAD-Infektionen (Kunstherz)",            "S. aureus, Candida, Gramneg.",                         "Driveline-Infektion, Pumpentaschen-Infektion",   "4–6 Wochen"),
            new ChildDef("Katheter- und Device-Infektionen","Neurostimulatoren-Infektion",             "S. aureus, CoNS",                                     "Tascheninfektion, Elektrodinfektion",            "4–6 Wochen"),

            // ---- Tropeninfektionskrankheiten (additional) ----
            new ChildDef("Tropeninfektionskrankheiten",  "Viszerale Leishmaniose (Kala-Azar)",          "Leishmania donovani",                                 "Fieber, Splenomegalie, Kachexie",                "28–30 Tage"),
            new ChildDef("Tropeninfektionskrankheiten",  "Kutane Leishmaniose",                         "Leishmania major/tropica",                            "Ulzerierende Hautläsionen",                      "20–28 Tage"),
            new ChildDef("Tropeninfektionskrankheiten",  "Schistosomiasis",                            "Schistosoma mansoni/haematobium",                     "Katayama-Syndrom, chronische Organschäden",      "1–2 Tage Praziquantel"),
            new ChildDef("Tropeninfektionskrankheiten",  "Intestinale Amöbiasis",                      "Entamoeba histolytica",                                "Amöben-Dysenterie, Leberabszess",                "7–10 Tage"),
            new ChildDef("Tropeninfektionskrankheiten",  "Chikungunya-Fieber",                         "Chikungunya-Virus, Aedes-Mücke",                      "Arthralgie, Fieber, Exanthem",                   "supportiv"),
            new ChildDef("Tropeninfektionskrankheiten",  "Zika-Virus-Infektion",                       "Zika-Virus, Aedes-Mücke",                             "Exanthem, Fieber, Mikrozephalie (Fetus)",        "supportiv"),
            new ChildDef("Tropeninfektionskrankheiten",  "Gelbfieber",                                 "Gelbfieber-Virus, Flavivirus",                        "Ikterus, Hämorrhagie, Hepatitis",                "supportiv"),
            new ChildDef("Tropeninfektionskrankheiten",  "Leptospirose",                               "Leptospira interrogans",                               "Weil-Krankheit: Ikterus, Nierenversagen",        "7 Tage"),
            new ChildDef("Tropeninfektionskrankheiten",  "Brucellose",                                 "Brucella melitensis/abortus",                         "Undulierendes Fieber, Arthralgien",              "6 Wochen"),
            new ChildDef("Tropeninfektionskrankheiten",  "Rickettsia (Fleckfieber)",                   "Rickettsia typhi/prowazekii",                         "Exanthem, Eschar, Fieber",                       "7–14 Tage Doxycyclin"),

            // ---- Tuberkulose (additional) ----
            new ChildDef("Tuberkulose und Mykobakteriosen","Latente Tuberkulose (LTBI) – Therapie",    "M. tuberculosis, IGRA/TST pos.",                      "Präventivbehandlung vor Immunsuppression",       "3–9 Monate"),
            new ChildDef("Tuberkulose und Mykobakteriosen","Extensively Drug-Resistant TB (XDR-TB)",   "Resistent gegen INH, RIF + FQ + Injectables",         "Nur wenige Wirkstoffe verfügbar",                "24+ Monate"),
            new ChildDef("Tuberkulose und Mykobakteriosen","M.-avium-Komplex (MAC) bei HIV",           "Mycobacterium avium-intracellulare",                  "Disseminiert, CD4 < 50",                         "12 Monate"),
            new ChildDef("Tuberkulose und Mykobakteriosen","Schnell wachsende Mykobakteriosen",        "M. abscessus, M. chelonae, M. fortuitum",             "Weichteil-, Lungen- oder disseminierte Infektion","variabel, > 6 Monate"),

            // ---- STI (additional) ----
            new ChildDef("Sexuell übertragbare Infektionen","Lymphogranuloma venereum (LGV)",          "Chlamydia trachomatis L1–L3",                         "Inguinale Lymphadenopathie, Proktitis",          "21 Tage Doxycyclin"),
            new ChildDef("Sexuell übertragbare Infektionen","Weicher Schanker (Ulcus molle)",          "Haemophilus ducreyi",                                 "Schmerzhaftes Ulkus, inguinale Adenopathie",     "Einmaldosis Azithromycin"),
            new ChildDef("Sexuell übertragbare Infektionen","Genitale Warzen (HPV)",                   "Humanes Papillomvirus 6, 11",                         "Condylomata acuminata",                          "topisch / ablativ"),
            new ChildDef("Sexuell übertragbare Infektionen","HIV-Primärinfektion (akute HIV-Erkrankung)","HIV-1, Window-Period",                               "Mononukleose-ähnliches Bild, VL sehr hoch",     "ART sofort beginnen"),
            new ChildDef("Sexuell übertragbare Infektionen","Trichomonaden-Infektion",                 "Trichomonas vaginalis",                                "Schaumiger Fluor, Juckreiz",                     "Einmaldosis Metronidazol"),

            // ---- Endogen reaktiviert (additional) ----
            new ChildDef("Endogen reaktivierte Infektionen","CMV-Reaktivierung nach Transplantation",  "CMV, EBV-Reaktivierung",                              "CMV-PCR > threshold, Organbeteiligung",          "14–21 Tage"),
            new ChildDef("Endogen reaktivierte Infektionen","EBV-Reaktivierung (PTLD)",                "Post-Transplant Lymphoproliferative Disease",         "B-Zell-Proliferation, LDH erhöht",              "Reduktion IS + Rituximab"),
            new ChildDef("Endogen reaktivierte Infektionen","Toxoplasmose-Reaktivierung",              "Toxoplasma gondii, Serologie IgG pos.",               "Ring-enhancing Läsionen, CD4 < 100",             "6 Wochen akut"),

            // ---- Virale Atemwegsinfektionen (additional) ----
            new ChildDef("Virale Atemwegsinfektionen",   "Humanes Metapneumovirus (hMPV)",              "hMPV, ältere und immunsupprimierte Patienten",        "Bronchiolitis, Pneumonie",                       "supportiv"),
            new ChildDef("Virale Atemwegsinfektionen",   "MERS-CoV-Infektion",                         "Middle East Respiratory Syndrome CoV",                "Schwere Pneumonie, Nierenversagen",              "supportiv"),
            new ChildDef("Virale Atemwegsinfektionen",   "Adenovirus-Pneumonie",                        "Adenovirus Typ 3, 4, 7",                             "Schwer bei Immunsupprimierten",                  "Cidofovir (schwer)"),
            new ChildDef("Virale Atemwegsinfektionen",   "Parainfluenza-Pneumonie",                     "PIV 1–4, besonders bei Transplant.",                 "Croup, Bronchiolitis, Pneumonie",                "supportiv / DAS181 exp."),

            // ---- Mykotische Infektionen (additional) ----
            new ChildDef("Mykotische Infektionen",       "Aspergillus-Tracheobronchitis",               "Aspergillus fumigatus, Transplantation",              "Pseudomembranen in Bronchoskopie",               "6–12 Wochen"),
            new ChildDef("Mykotische Infektionen",       "Fusarium-Infektion",                          "Fusarium solani, Immunsupprimiert",                  "Haut- und Lungenläsionen, Fungämie",             "Voriconazol + L-AMB"),
            new ChildDef("Mykotische Infektionen",       "Cryptococcus-Pneumonie",                      "Cryptococcus neoformans/gattii",                     "Noduläre Läsionen, Pleuraerguss",                "2 Wochen Induktion"),
            new ChildDef("Mykotische Infektionen",       "Talaromyces marneffei-Infektion",             "Endemisch in Südostasien, AIDS",                      "Fieber, Hautläsionen, Lymphadenopathie",         "2 Wochen AMB → Itra"),
            new ChildDef("Mykotische Infektionen",       "Blastomykose",                                "Blastomyces dermatitidis, Nordamerika",               "Pneumonie, kutane Läsionen",                     "6–12 Monate Itraconazol"),
            new ChildDef("Mykotische Infektionen",       "Kokkzidioidomykose",                          "Coccidioides immitis/posadasii",                     "Halbwüste USA, schwere Pneumonie",               "3–6 Monate Fluconazol"),

            // ---- Gastrointestinale Infektionen (additional) ----
            new ChildDef("Gastrointestinale Infektionen","EHEC-Infektion (O157:H7)",                   "Shigatoxin-produzierende E. coli",                    "Blutige Diarrhö, HUS-Risiko",                    "supportiv, kein ATB"),
            new ChildDef("Gastrointestinale Infektionen","Yersinia-Enteritis",                         "Yersinia enterocolitica/pseudotuberculosis",           "Pseudoappendizitis, mesenteriale Lymphadenitis",  "5–7 Tage (schw. Verlauf)"),
            new ChildDef("Gastrointestinale Infektionen","Hepatitis A",                                "HAV, fäkal-orale Übertragung",                        "Ikterus, erhöhte Transaminasen, selbstlimitierend","supportiv"),
            new ChildDef("Gastrointestinale Infektionen","Hepatitis B (akut)",                         "HBV",                                                 "Ikterus, HBsAg pos., Fulminant < 1%",            "supportiv / TDF bei schwer"),
            new ChildDef("Gastrointestinale Infektionen","Hepatitis C (akut)",                         "HCV, Blut-Blut-Kontakt",                              "Anti-HCV pos., HCV-RNA nachweisbar",             "8–12 Wochen DAA"),
            new ChildDef("Gastrointestinale Infektionen","Cholera",                                    "Vibrio cholerae O1/O139",                             "Reiswasserstühle, schwere Dehydratation",        "3 Tage Doxycyclin"),

            // ---- Infektionen bei Neutropenie (additional) ----
            new ChildDef("Infektionen bei Neutropenie",  "Empirische antimykotische Therapie",          "Candida spp., Aspergillus spp.",                     "Persistierendes Fieber > 4 Tage trotz ATB",      "bis Neutropenieende"),
            new ChildDef("Infektionen bei Neutropenie",  "Perianale Infektion bei Neutropenie",        "S. aureus, Gramneg., Anaerobier",                     "Perianale Schwellung, Schmerzen",                "10–14 Tage"),
            new ChildDef("Infektionen bei Neutropenie",  "Pneumonie bei Neutropenie",                  "Aspergillus, Gramneg., Pneumocystis",                 "CT: Halo-Zeichen, diffuses Infiltrat",           "6–12 Wochen"),
            new ChildDef("Infektionen bei Neutropenie",  "Invasive Mykose bei AML",                    "Aspergillus, Candida, Fusarium",                      "Während Induktionschemotherapie",                "variabel"),

            // ---- Augeninfektionen (additional) ----
            new ChildDef("Endophthalmitis und Augeninfektionen","Orbitaphlegmone",                     "S. aureus, S. pneumoniae, H. influenzae",             "Proptosis, Schmerzen, Diplopie",                 "10–14 Tage"),
            new ChildDef("Endophthalmitis und Augeninfektionen","Dakryozystitis (akute)",              "S. aureus, S. pneumoniae",                            "Schwellung mediale Orbita, eitriger Ausfluss",   "7–14 Tage"),
            new ChildDef("Endophthalmitis und Augeninfektionen","Gonokokken-Konjunktivitis",            "Neisseria gonorrhoeae",                               "Hyperakute eitrige Konjunktivitis",              "Einmaldosis Ceftriaxon"),
            new ChildDef("Endophthalmitis und Augeninfektionen","CMV-Retinitis",                       "CMV, CD4 < 50",                                       "Kissing-fish Läsion in der Funduskopie",         "Ganciclovir i.v. Induktion"),
    };

    private List<Type> insertChildTypes(List<Type> rootTypes, List<EventType> eventTypes) {
        if (rootTypes.isEmpty() || eventTypes.isEmpty()) return List.of();

        EventType therapieET = eventTypes.stream()
                .filter(e -> e.getId() != null && e.getId() == 2L).findFirst()
                .orElse(eventTypes.getFirst());

        EventType prophylaxeET = eventTypes.stream()
                .filter(e -> e.getId() != null && e.getId() == 1L).findFirst()
                .orElse(eventTypes.getFirst());

        List<Type> existing = typeRepository.findAll();

        for (ChildDef def : CHILD_DEFS) {
            // find parent
            Type parent = rootTypes.stream()
                    .filter(t -> t.getName().equalsIgnoreCase(def.parentName()))
                    .findFirst().orElse(null);
            if (parent == null) continue;

            final Long parentId = parent.getId();
            boolean exists = existing.stream()
                    .anyMatch(t -> t.getName().equalsIgnoreCase(def.name())
                            && t.getParentType() != null
                            && t.getParentType().getId().equals(parentId));
            if (!exists) {
                Type child = new Type();
                child.setName(def.name());
                child.setComment(def.comment());
                child.setDiagnosis(def.diagnosis());
                child.setDuration(def.duration());
                child.setParentType(parent);
                boolean isProphylaxe = def.parentName().toLowerCase().contains("prophylaxe");
                child.setEventType(isProphylaxe ? prophylaxeET : therapieET);
                typeRepository.save(child);
            }
        }

        long childCount = typeRepository.findAll().stream().filter(t -> t.getParentType() != null).count();
        log.info("  Child Types total: {}", childCount);
        return typeRepository.findAll().stream().filter(t -> t.getParentType() != null).toList();
    }

    // ===========================================================================
    // Treatments + MedDoses  (2 treatments per type, up to 3 MedDoses each)
    // ===========================================================================

    private void insertTreatmentsWithMedDoses(
            List<Type> allTypes,
            List<AntiInfective> antiInfectives) {
        if (antiInfectives.isEmpty()) return;

        int treatmentCount = 0;
        int medDoseCount   = 0;

        for (int typeIdx = 0; typeIdx < allTypes.size(); typeIdx++) {
            Type type = allTypes.get(typeIdx);

            boolean hasTreatments = treatmentRepository.findAll().stream()
                    .anyMatch(t -> t.getType() != null && t.getType().getId().equals(type.getId()));
            if (hasTreatments) continue;

            for (int rank = 1; rank <= 5; rank++) {
                Treatment treatment = new Treatment();
                treatment.setRank(rank);
                treatment.setComment(switch (rank) {
                    case 1 -> "Erstlinientherapie";
                    case 2 -> "Zweitlinientherapie";
                    case 3 -> "Drittlinientherapie";
                    case 4 -> "Reservetherapie";
                    default -> "Alternativtherapie";
                });
                treatment.setType(type);
                Treatment saved = treatmentRepository.save(treatment);
                treatmentCount++;

                // 4 MedDoses for ranks 1-3, 3 for ranks 4-5
                int numMeds = (rank <= 3) ? 4 : 3;
                for (int m = 0; m < numMeds; m++) {
                    int aiIdx = (typeIdx * 5 + rank + m) % antiInfectives.size();
                    AntiInfective ai = antiInfectives.get(aiIdx);

                    MedDose md = new MedDose();
                    md.setRank(m + 1);
                    md.setDose("1g");
                    md.setComment("");
                    md.setTreatment(saved);
                    md.setAntiInfective(ai);
                    medDoseRepository.save(md);
                    medDoseCount++;
                }
            }
        }
        log.info("  Treatments created: {}, MedDoses created: {}", treatmentCount, medDoseCount);
    }

    // ===========================================================================
    // TypeSystemLinks  (2 systems per type)
    // ===========================================================================

    private void insertTypeSystemLinks(
            List<Type> allTypes,
            List<com.salk.aris_backend.datamanagement.internal.entity.System> systems) {
        if (systems.isEmpty()) return;
        int linkCount = 0;
        for (int i = 0; i < allTypes.size(); i++) {
            Type type = allTypes.get(i);
            for (int j = 0; j < 3; j++) {
                com.salk.aris_backend.datamanagement.internal.entity.System sys =
                        systems.get((i * 3 + j) % systems.size());
                final Long sysId = sys.getId();
                boolean exists = systemTypeLinkRepository.findByType(type).stream()
                        .anyMatch(l -> l.getSystem().getId().equals(sysId));
                if (!exists) {
                    TypeSystemLink link = new TypeSystemLink();
                    link.setType(type);
                    link.setSystem(sys);
                    systemTypeLinkRepository.save(link);
                    linkCount++;
                }
            }
        }
        log.info("  TypeSystemLinks created: {}", linkCount);
    }

    // ===========================================================================
    // TypeCommonPathogenLinks  (3 pathogens per type)
    // ===========================================================================

    private void insertTypePathogenLinks(List<Type> allTypes, List<CommonPathogen> pathogens) {
        if (pathogens.isEmpty()) return;
        int linkCount = 0;
        for (int i = 0; i < allTypes.size(); i++) {
            Type type = allTypes.get(i);
            for (int j = 0; j < 5; j++) {
                CommonPathogen cp = pathogens.get((i * 5 + j) % pathogens.size());
                boolean exists = typeCommonPathogensLinkRepository
                        .findByTypeIdAndCommonPathogenId(type.getId(), cp.getId())
                        .isPresent();
                if (!exists) {
                    TypeCommonPathogenLink link = new TypeCommonPathogenLink();
                    link.setType(type);
                    link.setCommonPathogen(cp);
                    typeCommonPathogensLinkRepository.save(link);
                    linkCount++;
                }
            }
        }
        log.info("  TypeCommonPathogenLinks created: {}", linkCount);
    }
}
