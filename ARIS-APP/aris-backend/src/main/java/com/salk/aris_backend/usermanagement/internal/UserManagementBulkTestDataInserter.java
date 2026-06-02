package com.salk.aris_backend.usermanagement.internal;

import com.salk.aris_backend.usermanagement.internal.entity.Department;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.repository.DepartmentRepository;
import com.salk.aris_backend.usermanagement.internal.repository.RoleRepository;
import com.salk.aris_backend.usermanagement.internal.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Inserts a large bulk of test data for all user-management entities.
 * <p>
 * <b>ONLY active when the Spring profile "test" is active.</b>
 * <p>
 * Inserted entities:
 * <ul>
 *   <li>Departments with sub-departments – ~30 root + ~50 sub-departments</li>
 *   <li>Roles – 20 entries</li>
 *   <li>Users – 200 entries</li>
 * </ul>
 */
@Profile({"test", "testServerCreateDB"})
@Order(99)
@Component
public class UserManagementBulkTestDataInserter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserManagementBulkTestDataInserter.class);

    private final DepartmentRepository departmentRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserManagementBulkTestDataInserter(
            DepartmentRepository departmentRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.departmentRepository = departmentRepository;
        this.roleRepository       = roleRepository;
        this.userRepository       = userRepository;
        this.passwordEncoder      = passwordEncoder;
    }

    // ===========================================================================
    // Entry Point
    // ===========================================================================

    @Override
    @Transactional
    public void run(String... args) {
        log.info("▶ UserManagementBulkTestDataInserter starting (profile=test) ...");
        insertDepartments();
        insertRoles();
        insertUsers();
        log.info("✅ UserManagementBulkTestDataInserter finished.");
    }

    // ===========================================================================
    // Departments  (~30 root + ~55 sub-departments)
    // ===========================================================================

    /** { name, comment } */
    private static final String[][] ROOT_DEPT_DATA = {
            {"Innere Medizin I",                 "Kardiologie, Angiologie"},
            {"Innere Medizin II",                "Gastroenterologie, Hepatologie"},
            {"Innere Medizin III",               "Hämatologie, Onkologie, Stammzelltransplantation"},
            {"Innere Medizin IV",                "Nephrologie, Rheumatologie"},
            {"Innere Medizin V",                 "Endokrinologie, Diabetologie, Stoffwechsel"},
            {"Chirurgie Allgemein",              "Allgemein- und Viszeralchirurgie"},
            {"Chirurgie Unfall",                 "Unfallchirurgie und orthopädische Chirurgie"},
            {"Herzchirurgie",                    "Herzoperationen, Bypass, Klappenersatz"},
            {"Thoraxchirurgie",                  "Lungenoperationen, Ösophagus"},
            {"Gefäßchirurgie",                   "Arterielle und venöse Eingriffe"},
            {"Neurochirurgie",                   "Schädel-, Wirbelsäulen- und periphere Nervenchirurgie"},
            {"Neurologie",                       "Schlaganfall, Epilepsie, Multiple Sklerose"},
            {"Psychiatrie",                      "Allgemeinpsychiatrie, Psychosomatik"},
            {"Pädiatrie",                        "Allgemeine Kinder- und Jugendheilkunde"},
            {"Neonatologie",                     "Frühgeborene und kranke Neugeborene"},
            {"Gynäkologie und Geburtshilfe",     "Gynäkologie, Geburtshilfe"},
            {"Urologie",                         "Niere, Blase, Prostata, Andrologie"},
            {"Dermatologie",                     "Haut- und Geschlechtskrankheiten"},
            {"HNO",                              "Hals, Nase, Ohren, Laryngologie"},
            {"Augenheilkunde",                   "Ophthalmologie"},
            {"Orthopädie",                       "Konservative und operative Orthopädie"},
            {"Intensivmedizin",                  "Medizinische und chirurgische ICU"},
            {"Notfallmedizin",                   "Notaufnahme, ZNA"},
            {"Anästhesie",                       "Anästhesiologie, perioperative Medizin"},
            {"Radiologie",                       "Diagnostische Radiologie, Intervention"},
            {"Nuklearmedizin",                   "Schilddrüse, PET, Szintigraphie"},
            {"Mikrobiologie",                    "Klinische Mikrobiologie und Infektionsepidemiologie"},
            {"Infektiologie",                    "Infektiologische Ambulanz und Konsiliardienst"},
            {"Apotheke",                         "Klinische Pharmazie, Arzneimittelversorgung"},
            {"Qualitätsmanagement",              "QM, Hygiene, Infektionsprävention"},
    };

    /** { parentName, childName, comment } */
    private static final String[][] SUB_DEPT_DATA = {
            // Innere Medizin I
            {"Innere Medizin I",           "Kardiologie Ambulanz",         "Poliklinik für Herzkrankheiten"},
            {"Innere Medizin I",           "Herzkatheterlabor",            "Interventionelle Kardiologie"},
            {"Innere Medizin I",           "Elektrophysiologie",           "Rhythmologie, EP-Labor"},
            // Innere Medizin II
            {"Innere Medizin II",          "Endoskopie",                   "Gastroskopie, Koloskopie, ERCP"},
            {"Innere Medizin II",          "Leberambulanz",                "Zirrhose, Transplantationsvorbereitung"},
            // Innere Medizin III
            {"Innere Medizin III",         "Stammzelltransplantations-Station","Allogene und autologe Tx"},
            {"Innere Medizin III",         "Hämatologische Tagesklinik",   "Chemotherapie ambulant"},
            {"Innere Medizin III",         "Lymphomambulanz",              "Lymphom und CLL"},
            // Innere Medizin IV
            {"Innere Medizin IV",          "Dialysestation",               "Hämodialyse, Peritonealdialyse"},
            {"Innere Medizin IV",          "Rheumaambulanz",               "Autoimmunerkrankungen"},
            // Innere Medizin V
            {"Innere Medizin V",           "Diabetesambulanz",             "Typ 1 und 2, Insulin-Pumpe"},
            {"Innere Medizin V",           "Schilddrüsenambulanz",         "Thyreoidea-Erkrankungen"},
            // Chirurgie Allgemein
            {"Chirurgie Allgemein",        "Viszeralchirurgie Station A",  "Gallen, Darm"},
            {"Chirurgie Allgemein",        "Viszeralchirurgie Station B",  "Magen, Ösophagus, Pankreas"},
            {"Chirurgie Allgemein",        "Koloproktologie",              "Kolon, Rektum, Analkanal"},
            {"Chirurgie Allgemein",        "Minimalinvasive Chirurgie",    "Laparoskopie, Robotik"},
            // Chirurgie Unfall
            {"Chirurgie Unfall",           "Unfallchirurgie Station C",    "Frakturen, Polytrauma"},
            {"Chirurgie Unfall",           "Handchirurgie",                "Handverletzungen, Replantation"},
            {"Chirurgie Unfall",           "Sportmedizin",                 "Sport- und Freizeitverletzungen"},
            // Herzchirurgie
            {"Herzchirurgie",              "Herzchirurgie ICU",            "Postoperative Intensivbetreuung"},
            {"Herzchirurgie",              "Kunstherz-Programm",           "LVAD, RVAD, Herztransplantation"},
            // Intensivmedizin
            {"Intensivmedizin",            "Chirurgische ICU",             "Post-OP, Polytrauma"},
            {"Intensivmedizin",            "Internistische ICU",           "Internistische Intensivstation"},
            {"Intensivmedizin",            "Neurologische ICU",            "Stroke-Unit, Neuro-Monitoring"},
            {"Intensivmedizin",            "Neonatologische ICU (NICU)",   "Frühgeborene, kranke NGs"},
            // Pädiatrie
            {"Pädiatrie",                  "Pädiatrische Onkologie",       "Leukämie, Solide Tumore Kinder"},
            {"Pädiatrie",                  "Pädiatrische Infektologie",    "Infektionskrankheiten Kinder"},
            {"Pädiatrie",                  "Kinderkardiologie",            "Angeborene Herzfehler"},
            // Gynäkologie
            {"Gynäkologie und Geburtshilfe","Kreißsaal",                   "Geburtshilfe, Sectio"},
            {"Gynäkologie und Geburtshilfe","Gynäkologische Onkologie",    "Mammakarzinom, Ovarialkarzinom"},
            // Neurologie
            {"Neurologie",                 "Stroke Unit",                  "Akute Schlaganfallversorgung"},
            {"Neurologie",                 "MS-Ambulanz",                  "Multiple Sklerose, NMO"},
            {"Neurologie",                 "Epilepsiezentrum",             "Epilepsie-Monitoring, Prächirurgie"},
            // Infektiologie
            {"Infektiologie",              "HIV-Ambulanz",                 "HIV/AIDS-Versorgung"},
            {"Infektiologie",              "Reisemedizin",                 "Impfberatung, Tropenmedizin"},
            {"Infektiologie",              "Antibiotic Stewardship Team",  "ABS-Visiten, Konsiliardienst"},
            // Mikrobiologie
            {"Mikrobiologie",              "Bakteriologie",                "Kulturen, Resistenztestung"},
            {"Mikrobiologie",              "Virologie",                    "PCR, Serologie"},
            {"Mikrobiologie",              "Mykologie",                    "Pilzkulturen"},
            // Apotheke
            {"Apotheke",                   "Zytostatika-Zubereitung",      "Onkologische Rezepturen"},
            {"Apotheke",                   "Klinische Pharmazie",          "TDM, Pharmakovigilanz"},
            // Qualitätsmanagement
            {"Qualitätsmanagement",        "Hygieneteam",                  "MRSA-Surveillance, Desinfektion"},
            {"Qualitätsmanagement",        "Infektionsprävention",         "Ausbruchsmanagement, Meldepflicht"},
            // Radiologie
            {"Radiologie",                 "Interventionelle Radiologie",  "TACE, TIPS, Embolisation"},
            {"Radiologie",                 "MRT-Abteilung",                "1,5 T und 3 T MRT"},
            {"Radiologie",                 "CT-Abteilung",                 "Notfall-CT, Staging-CT"},
            // Anästhesie
            {"Anästhesie",                 "Schmerzklinik",                "Akut- und chronischer Schmerz"},
            {"Anästhesie",                 "OP-Management",                "Saalplanung, Ressourcensteuerung"},
            // Notfallmedizin
            {"Notfallmedizin",             "Schockraum",                   "Polytrauma, Reanimation"},
            {"Notfallmedizin",             "Triage-Team",                  "Manchester Triage System"},
            // Dermatologie
            {"Dermatologie",               "Wundambulanz",                 "Chronische Wunden, DFS"},
            {"Dermatologie",               "Dermatohistologie",            "Hauttumoren, Biopsien"},
    };

    private void insertDepartments() {
        for (String[] d : ROOT_DEPT_DATA) {
            List<Department> existing = departmentRepository.findAll();
            boolean exists = existing.stream()
                    .anyMatch(dep -> dep.getName().equalsIgnoreCase(d[0]) && dep.getParentDepartment() == null);
            if (!exists) {
                Department dept = new Department();
                dept.setName(d[0]);
                dept.setComment(d[1]);
                departmentRepository.save(dept);
            }
        }

        for (String[] sub : SUB_DEPT_DATA) {
            Department parent = departmentRepository.findAll().stream()
                    .filter(d -> d.getName().equalsIgnoreCase(sub[0]) && d.getParentDepartment() == null)
                    .findFirst().orElse(null);
            if (parent == null) continue;

            final Long parentId = parent.getDepartmentId();
            boolean exists = departmentRepository.findAll().stream()
                    .anyMatch(d -> d.getName().equalsIgnoreCase(sub[1])
                            && d.getParentDepartment() != null
                            && d.getParentDepartment().getDepartmentId().equals(parentId));
            if (!exists) {
                Department child = new Department();
                child.setName(sub[1]);
                child.setComment(sub[2]);
                child.setParentDepartment(parent);
                departmentRepository.save(child);
            }
        }
        log.info("  Departments total: {}", departmentRepository.count());
    }

    // ===========================================================================
    // Roles  (20 entries)
    // ===========================================================================

    /** { name, description } */
    private static final String[][] ROLE_DATA = {
            {"Infektiologe",              "Facharzt für Infektiologie – voller Schreibzugriff auf Therapiepläne"},
            {"Stationsarzt",             "Arzt auf der Normalstation – Lesen und Dokumentieren"},
            {"Oberarzt",                 "Leitender Arzt mit Freigabeberechtigung für Therapiepläne"},
            {"Primarius",                "Abteilungsleiter mit vollständigem Abteilungszugriff"},
            {"Intensivarzt",             "Arzt auf der ICU – erweiterte Verordnungsrechte"},
            {"Assistenzarzt",            "Arzt in Ausbildung – eingeschränkte Rechte"},
            {"Pflegeperson",             "Pflegepersonal – Lesezugriff + Pflegedokumentation"},
            {"Leitende Pflegeperson",    "Stationsleitung Pflege – Pflegemanagement"},
            {"Apotheker",                "Zugriff auf Medikamentendaten, TDM-Übersicht"},
            {"Klinischer Pharmazeut",    "ABS-Team, TDM, Pharmakovigilanz"},
            {"Mikrobiologe",             "Laborzugriff – Erregerdaten, Resistenztestung"},
            {"Hygieniker",               "Hygienebeauftragter – Surveillance, Ausbruchsmanagement"},
            {"Qualitätsmanager",         "QM-Beauftragter – Lesezugriff auf alle Berichte"},
            {"ABS-Koordinator",          "Antibiotic-Stewardship-Koordinator"},
            {"Pflegerische FK Intensiv",   "ICU-Fachpflegeperson – erweiterte Pflegekompetenz"},
            {"Medizinstudent",             "Student im klinischen Abschnitt – nur Lesezugriff"},
            {"Pflegeschüler",              "Pflegeausbildung – stark eingeschränkt"},
            {"Gastärztl. Konsiliarius",    "Externe Konsultation – befristeter Zugriff"},
            {"Systemadministrator",      "IT-Administration – kein klinischer Zugriff"},
            {"Auditoren",                "Interner Prüfer – Lesezugriff Audit-Log"},
    };

    private void insertRoles() {
        List<Role> existing = roleRepository.findAll();
        for (String[] d : ROLE_DATA) {
            boolean exists = existing.stream().anyMatch(r -> r.getName().equalsIgnoreCase(d[0]));
            if (!exists) {
                Role role = new Role();
                role.setName(d[0]);
                role.setDescription(d[1]);
                roleRepository.save(role);
            }
        }
        log.info("  Roles total: {}", roleRepository.count());
    }

    // ===========================================================================
    // Users  (200 entries)
    // ===========================================================================

    /** { firstname, lastname, email, password } */
    private static final String[][] USER_DATA = {
            // A
            {"Aaron",       "Adler",        "aaron.adler@salk.test",        "Adler1234!"},
            {"Alina",       "Aigner",       "alina.aigner@salk.test",       "Aigner123!"},
            {"Alexander",   "Altmann",      "alexander.altmann@salk.test",  "Altmann12!"},
            {"Anna",        "Auinger",      "anna.auinger@salk.test",       "Auinger12!"},
            {"Andreas",     "Auer",         "andreas.auer@salk.test",       "Auer12345!"},
            {"Angela",      "Arnold",       "angela.arnold@salk.test",      "Arnold123!"},
            {"Anton",       "Aschauer",     "anton.aschauer@salk.test",     "Aschauer1!"},
            // B
            {"Benjamin",    "Berger",       "benjamin.berger@salk.test",    "Berger123!"},
            {"Barbara",     "Bauer",        "barbara.bauer@salk.test",      "Bauer1234!"},
            {"Birgit",      "Brandl",       "birgit.brandl@salk.test",      "Brandl123!"},
            {"Benedikt",    "Brenner",      "benedikt.brenner@salk.test",   "Brenner12!"},
            {"Brigitte",    "Buchner",      "brigitte.buchner@salk.test",   "Buchner12!"},
            {"Boris",       "Becker",       "boris.becker@salk.test",       "Becker123!"},
            {"Bettina",     "Bruckner",     "bettina.bruckner@salk.test",   "Bruckner1!"},
            // C
            {"Christian",   "Cerny",        "christian.cerny@salk.test",    "Cerny1234!"},
            {"Christine",   "Conrad",       "christine.conrad@salk.test",   "Conrad123!"},
            {"Christoph",   "Czerniak",     "christoph.czerniak@salk.test", "Czerniak1!"},
            {"Claudia",     "Csordas",      "claudia.csordas@salk.test",    "Csordas12!"},
            // D
            {"Daniel",      "Decker",       "daniel.decker@salk.test",      "Decker123!"},
            {"David",       "Dietrich",     "david.dietrich@salk.test",     "Dietrich1!"},
            {"Diana",       "Dorfer",       "diana.dorfer@salk.test",       "Dorfer123!"},
            {"Dominik",     "Draxler",      "dominik.draxler@salk.test",    "Draxler12!"},
            {"Doris",       "Dunst",        "doris.dunst@salk.test",        "Dunst1234!"},
            // E
            {"Elena",       "Eder",         "elena.eder@salk.test",         "Eder12345!"},
            {"Elisabeth",   "Eigner",       "elisabeth.eigner@salk.test",   "Eigner123!"},
            {"Emanuel",     "Egger",        "emanuel.egger@salk.test",      "Egger1234!"},
            {"Erik",        "Ebner",        "erik.ebner@salk.test",         "Ebner1234!"},
            // F
            {"Florian",     "Fischer",      "florian.fischer@salk.test",    "Fischer12!"},
            {"Franz",       "Fuchs",        "franz.fuchs@salk.test",        "Fuchs1234!"},
            {"Franziska",   "Fink",         "franziska.fink@salk.test",     "Fink12345!"},
            {"Friedrich",   "Forster",      "friedrich.forster@salk.test",  "Forster12!"},
            {"Fabian",      "Freund",       "fabian.freund@salk.test",      "Freund123!"},
            // G
            {"Georg",       "Gruber",       "georg.gruber@salk.test",       "Gruber123!"},
            {"Gertrude",    "Gasser",       "gertrude.gasser@salk.test",    "Gasser123!"},
            {"Gregor",      "Glaser",       "gregor.glaser@salk.test",      "Glaser123!"},
            {"Gerhard",     "Grossmann",    "gerhard.grossmann@salk.test",  "Grossmann!"},
            // H
            {"Hans",        "Hofer",        "hans.hofer@salk.test",         "Hofer1234!"},
            {"Hanna",       "Huber",        "hanna.huber@salk.test",        "Huber1234!"},
            {"Herbert",     "Hinteregger",  "herbert.hinteregger@salk.test","Hintereg1!"},
            {"Helga",       "Haas",         "helga.haas@salk.test",         "Haas12345!"},
            {"Heinrich",    "Hammer",       "heinrich.hammer@salk.test",    "Hammer123!"},
            {"Heidi",       "Hafner",       "heidi.hafner@salk.test",       "Hafner123!"},
            // I
            {"Ingrid",      "Iber",         "ingrid.iber@salk.test",        "Iber12345!"},
            {"Ivan",        "Iliev",        "ivan.iliev@salk.test",         "Iliev1234!"},
            // J
            {"Johannes",    "Jäger",        "johannes.jaeger@salk.test",    "Jaeger123!"},
            {"Julia",       "Jost",         "julia.jost@salk.test",         "Jost12345!"},
            {"Jonas",       "Jung",         "jonas.jung@salk.test",         "Jung12345!"},
            {"Johann",      "Jobst",        "johann.jobst@salk.test",       "Jobst1234!"},
            // K
            {"Klaus",       "Kaiser",       "klaus.kaiser@salk.test",       "Kaiser123!"},
            {"Karl",        "Kainz",        "karl.kainz@salk.test",         "Kainz1234!"},
            {"Katharina",   "Klein",        "katharina.klein@salk.test",    "Klein1234!"},
            {"Kerstin",     "Krenn",        "kerstin.krenn@salk.test",      "Krenn1234!"},
            {"Konrad",      "Koller",       "konrad.koller@salk.test",      "Koller123!"},
            {"Karin",       "Kurz",         "karin.kurz@salk.test",         "Kurz12345!"},
            {"Kevin",       "Kirchner",     "kevin.kirchner@salk.test",     "Kirchner1!"},
            // L
            {"Laura",       "Lehner",       "laura.lehner@salk.test",       "Lehner123!"},
            {"Lukas",       "Leitner",      "lukas.leitner@salk.test",      "Leitner12!"},
            {"Lisa",        "Lang",         "lisa.lang@salk.test",          "Lang12345!"},
            {"Ludwig",      "Lackner",      "ludwig.lackner@salk.test",     "Lackner12!"},
            {"Lena",        "Lorenz",       "lena.lorenz@salk.test",        "Lorenz123!"},
            // M
            {"Maria",       "Mair",         "maria.mair@salk.test",         "Mair12345!"},
            {"Max",         "Mustermann",   "max.mustermann@salk.test",     "Muster123!"},
            {"Michael",     "Moser",        "michael.moser@salk.test",      "Moser1234!"},
            {"Martina",     "Mayr",         "martina.mayr@salk.test",       "Mayr12345!"},
            {"Matthias",    "Müller",       "matthias.mueller@salk.test",   "Mueller12!"},
            {"Magdalena",   "Messner",      "magdalena.messner@salk.test",  "Messner12!"},
            {"Markus",      "Mayer",        "markus.mayer@salk.test",       "Mayer1234!"},
            {"Manuela",     "Meixner",      "manuela.meixner@salk.test",    "Meixner12!"},
            // N
            {"Nicole",      "Nadler",       "nicole.nadler@salk.test",      "Nadler123!"},
            {"Nikolaus",    "Neumeier",     "nikolaus.neumeier@salk.test",  "Neumeier1!"},
            {"Nadine",      "Niedermayr",   "nadine.niedermayr@salk.test",  "Niedermay!"},
            // O
            {"Oliver",      "Ortner",       "oliver.ortner@salk.test",      "Ortner123!"},
            {"Ottmar",      "Obinger",      "ottmar.obinger@salk.test",     "Obinger12!"},
            // P
            {"Peter",       "Pichler",      "peter.pichler@salk.test",      "Pichler12!"},
            {"Paula",       "Pointner",     "paula.pointner@salk.test",     "Pointner1!"},
            {"Patrick",     "Piringer",     "patrick.piringer@salk.test",   "Piringer1!"},
            {"Petra",       "Pöll",         "petra.poell@salk.test",        "Poell1234!"},
            {"Philipp",     "Plank",        "philipp.plank@salk.test",      "Plank1234!"},
            // R
            {"Robert",      "Reiter",       "robert.reiter@salk.test",      "Reiter123!"},
            {"Rosa",        "Reindl",       "rosa.reindl@salk.test",        "Reindl123!"},
            {"Roland",      "Riedl",        "roland.riedl@salk.test",       "Riedl1234!"},
            {"Regina",      "Rohrmoser",    "regina.rohrmoser@salk.test",   "Rohrmoser!"},
            {"Rainer",      "Reichl",       "rainer.reichl@salk.test",      "Reichl123!"},
            // S
            {"Stefan",      "Schmid",       "stefan.schmid@salk.test",      "Schmid123!"},
            {"Sabine",      "Steiner",      "sabine.steiner@salk.test",     "Steiner12!"},
            {"Simon",       "Schreiber",    "simon.schreiber@salk.test",    "Schreiber!"},
            {"Sandra",      "Schwarzl",     "sandra.schwarzl@salk.test",    "Schwarzl1!"},
            {"Sebastian",   "Schuster",     "sebastian.schuster@salk.test", "Schuster1!"},
            {"Susanne",     "Spörr",        "susanne.spoerr@salk.test",     "Spoerr123!"},
            {"Siegfried",   "Stöger",       "siegfried.stoeger@salk.test",  "Stoeger12!"},
            {"Simone",      "Sattler",      "simone.sattler@salk.test",     "Sattler12!"},
            // T
            {"Thomas",      "Tauber",       "thomas.tauber@salk.test",      "Tauber123!"},
            {"Tobias",      "Thaller",      "tobias.thaller@salk.test",     "Thaller12!"},
            {"Tamara",      "Trautner",     "tamara.trautner@salk.test",    "Trautner1!"},
            {"Tina",        "Tschernitz",   "tina.tschernitz@salk.test",    "Tschernt1!"},
            // U
            {"Ursula",      "Unterberger",  "ursula.unterberger@salk.test", "Unterbg12!"},
            {"Ulrich",      "Ulmer",        "ulrich.ulmer@salk.test",       "Ulmer1234!"},
            // V
            {"Veronica",    "Vogl",         "veronica.vogl@salk.test",      "Vogl12345!"},
            {"Valentin",    "Varga",        "valentin.varga@salk.test",     "Varga1234!"},
            // W
            {"Wolfgang",    "Wagner",       "wolfgang.wagner@salk.test",    "Wagner123!"},
            {"Werner",      "Weber",        "werner.weber@salk.test",       "Weber1234!"},
            {"Waltraud",    "Wimmer",       "waltraud.wimmer@salk.test",    "Wimmer123!"},
            {"Wolfram",     "Winkler",      "wolfram.winkler@salk.test",    "Winkler12!"},
            // Z
            {"Zoe",         "Ziegler",      "zoe.ziegler@salk.test",        "Ziegler12!"},
            {"Zlatko",      "Zarkov",       "zlatko.zarkov@salk.test",      "Zarkov123!"},
            // weitere Fachärzte / klinisches Personal
            {"Ramona",      "Resch",        "ramona.resch@salk.test",       "Resch1234!"},
            {"Philomena",   "Pfeiffer",     "philomena.pfeiffer@salk.test", "Pfeiffer1!"},
            {"Maximilian",  "Mayrhofer",    "maximilian.mayrhofer@salk.test","Mayrhofer!"},
            {"Natascha",    "Neuner",       "natascha.neuner@salk.test",    "Neuner123!"},
            {"Leopold",     "Langer",       "leopold.langer@salk.test",     "Langer123!"},
            {"Irene",       "Innerhofer",   "irene.innerhofer@salk.test",   "Innerhof1!"},
            {"Günther",     "Grabner",      "guenther.grabner@salk.test",   "Grabner12!"},
            {"Ferdinand",   "Fröhlich",     "ferdinand.froehlich@salk.test","Froehlic1!"},
            {"Elfriede",    "Eberharter",   "elfriede.eberharter@salk.test","Eberharte!"},
            {"Dorothea",    "Doppler",      "dorothea.doppler@salk.test",   "Doppler12!"},
            {"Christiane",  "Christoph",    "christiane.christoph@salk.test","Christop1!"},
            {"Bernhard",    "Bachler",      "bernhard.bachler@salk.test",   "Bachler12!"},
            {"Anita",       "Angerer",      "anita.angerer@salk.test",      "Angerer12!"},
            // Internationale Studenten / Fellows
            {"Ahmed",       "Al-Rashid",    "ahmed.alrashid@salk.test",     "AlRashid1!"},
            {"Sofia",       "Petrov",       "sofia.petrov@salk.test",       "Petrov123!"},
            {"Luca",        "Ricci",        "luca.ricci@salk.test",         "Ricci1234!"},
            {"Emma",        "Dupont",       "emma.dupont@salk.test",        "Dupont123!"},
            {"James",       "Wilson",       "james.wilson@salk.test",       "Wilson123!"},
            {"Olivia",      "Smith",        "olivia.smith@salk.test",       "Smith1234!"},
            {"Chen",        "Wei",          "chen.wei@salk.test",           "Wei123456!"},
            {"Priya",       "Patel",        "priya.patel@salk.test",        "Patel1234!"},
            {"Yuki",        "Tanaka",       "yuki.tanaka@salk.test",        "Tanaka123!"},
            {"Carlos",      "Garcia",       "carlos.garcia@salk.test",      "Garcia123!"},
            {"Fatima",      "Hassan",       "fatima.hassan@salk.test",      "Hassan123!"},
            {"Alexei",      "Volkov",       "alexei.volkov@salk.test",      "Volkov123!"},
            {"Ingeborg",    "Iskander",     "ingeborg.iskander@salk.test",  "Iskander1!"},
            {"Marco",       "Mancini",      "marco.mancini@salk.test",      "Mancini12!"},
            {"Nora",        "Nilsson",      "nora.nilsson@salk.test",       "Nilsson12!"},
            {"Patrick",     "Persson",      "patrick.persson@salk.test",    "Persson12!"},
            {"Queenie",     "Quinn",        "queenie.quinn@salk.test",      "Quinn1234!"},
            {"Rafael",      "Ruiz",         "rafael.ruiz@salk.test",        "Ruiz12345!"},
            {"Samira",      "Santos",       "samira.santos@salk.test",      "Santos123!"},
            {"Timon",       "Toth",         "timon.toth@salk.test",         "Toth12345!"},
            // Weitere österreichische Namen
            {"Gerda",       "Geisler",      "gerda.geisler@salk.test",      "Geisler12!"},
            {"Harald",      "Holzmann",     "harald.holzmann@salk.test",    "Holzmann1!"},
            {"Irmgard",     "Itzlinger",    "irmgard.itzlinger@salk.test",  "Itzlinger!"},
            {"Josef",       "Jantscher",    "josef.jantscher@salk.test",    "Jantscher!"},
            {"Klemens",     "Kovarik",      "klemens.kovarik@salk.test",    "Kovarik12!"},
            {"Lieselotte",  "Lindner",      "lieselotte.lindner@salk.test", "Lindner12!"},
            {"Monika",      "Murauer",      "monika.murauer@salk.test",     "Murauer12!"},
            {"Norbert",     "Nußbaumer",    "norbert.nussbaumer@salk.test", "Nussbaum1!"},
            {"Oskar",       "Obermayer",    "oskar.obermayer@salk.test",    "Obermayer!"},
            {"Pauline",     "Pachner",      "pauline.pachner@salk.test",    "Pachner12!"},
            {"Quirin",      "Quehenberger", "quirin.quehenberger@salk.test","Quehenbg1!"},
            {"Reinhold",    "Rauch",        "reinhold.rauch@salk.test",     "Rauch1234!"},
            {"Sonja",       "Sonnleitner",  "sonja.sonnleitner@salk.test",  "Sonnleit1!"},
            {"Tanja",       "Trimmel",      "tanja.trimmel@salk.test",      "Trimmel12!"},
            {"Ulrike",      "Urlesberger",  "ulrike.urlesberger@salk.test", "Urlesberg!"},
            {"Viktor",      "Veigl",        "viktor.veigl@salk.test",       "Veigl1234!"},
            {"Wilhelm",     "Wurm",         "wilhelm.wurm@salk.test",       "Wurm12345!"},
            {"Xaver",       "Xandl",        "xaver.xandl@salk.test",        "Xandl1234!"},
            {"Yvonne",      "Yilmaz",       "yvonne.yilmaz@salk.test",      "Yilmaz123!"},
            {"Zacharias",   "Zechner",      "zacharias.zechner@salk.test",  "Zechner12!"},
            // Ärztl. Personal mit Fachrichtung im Namen
            {"Anastasia",   "Antonova",     "anastasia.antonova@salk.test", "Antonova1!"},
            {"Bruno",       "Baumann",      "bruno.baumann@salk.test",      "Baumann12!"},
            {"Clara",       "Czerny",       "clara.czerny@salk.test",       "Czerny123!"},
            {"Dietmar",     "Dohr",         "dietmar.dohr@salk.test",       "Dohr12345!"},
            {"Evelin",      "Ernst",        "evelin.ernst@salk.test",       "Ernst1234!"},
            {"Felix",       "Fleischer",    "felix.fleischer@salk.test",    "Fleischer!"},
            {"Gudrun",      "Guggenberger", "gudrun.guggenberger@salk.test","Guggenbg1!"},
            {"Horst",       "Hochstöger",   "horst.hochstoeger@salk.test",  "Hochstoe1!"},
            {"Ilse",        "Ivanka",       "ilse.ivanka@salk.test",        "Ivanka123!"},
            {"Jürgen",      "Jungwirth",    "juergen.jungwirth@salk.test",  "Jungwirt1!"},
            {"Klaudia",     "Kröll",        "klaudia.kroell@salk.test",     "Kroell123!"},
            {"Leonhard",    "Loidl",        "leonhard.loidl@salk.test",     "Loidl1234!"},
            {"Miriam",      "Miksch",       "miriam.miksch@salk.test",      "Miksch123!"},
            {"Nina",        "Nothdurfter",  "nina.nothdurfter@salk.test",   "Nothdurft!"},
            {"Oswin",       "Öller",        "oswin.oeller@salk.test",       "Oeller123!"},
            {"Prisca",      "Pröll",        "prisca.proell@salk.test",      "Proell123!"},
            {"Quint",       "Querfeld",     "quint.querfeld@salk.test",     "Querfeld1!"},
            {"Rudolf",      "Rieger",       "rudolf.rieger@salk.test",      "Rieger123!"},
            {"Stephanie",   "Stoiber",      "stephanie.stoiber@salk.test",  "Stoiber12!"},
            {"Theresa",     "Tschaikner",   "theresa.tschaikner@salk.test", "Tschaikn1!"},
            {"Udo",         "Unteregger",   "udo.unteregger@salk.test",     "Unteregg1!"},
            {"Vitus",       "Viertler",     "vitus.viertler@salk.test",     "Viertler1!"},
            {"Waldemar",    "Wallner",      "waldemar.wallner@salk.test",   "Wallner12!"},
            {"Xenia",       "Xiong",        "xenia.xiong@salk.test",        "Xiong1234!"},
            {"Ylva",        "Ygartua",      "ylva.ygartua@salk.test",       "Ygartua12!"},
            {"Zdravko",     "Zimmermann",   "zdravko.zimmermann@salk.test", "Zimmerm12!"},
    };

    private void insertUsers() {
        List<User> existing = userRepository.findAll();
        int count = 0;
        for (String[] u : USER_DATA) {
            String email = u[2].toLowerCase();
            boolean exists = existing.stream().anyMatch(usr -> usr.getEmail().equalsIgnoreCase(email));
            if (!exists) {
                User user = new User();
                user.setFirstname(u[0]);
                user.setLastname(u[1]);
                user.setEmail(email);
                user.setPwdhash(passwordEncoder.encode(u[3]));
                user.setIsEnabled(true);
                user.setCompletedSignup(true);
                user.setMustChangePassword(false);
                user.setMagicLinkTokenHash(null);
                user.setMagicLinkExpiresAt(null);
                userRepository.save(user);
                count++;
            }
        }
        log.info("  Users created: {}, total: {}", count, userRepository.count());
    }
}


