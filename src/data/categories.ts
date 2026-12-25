import type { CategoryItem } from "@/types/crossword";

export const CATEGORIES: CategoryItem[] = [
  { id: "az_tarix", name: "Azərbaycan tarixi", description: "Tarixi şəxsiyyətlər, dövlətlər və hadisələr", icon: "Landmark" },
  { id: "az_cografiya", name: "Azərbaycan coğrafiyası", description: "Şəhərlər, çaylar, dağlar və bölgələr", icon: "Map" },
  { id: "az_edebiyyat", name: "Azərbaycan ədəbiyyatı", description: "Şairlər, yazıçılar və əsərlər", icon: "BookOpen" },
  { id: "az_medeniyyet", name: "Azərbaycan mədəniyyəti", description: "Ənənələr, sənətkarlıq və irs", icon: "Sparkles" },
  { id: "atalar_sozleri", name: "Atalar sözləri", description: "Xalq hikməti və məsəllər", icon: "Quote" },
  { id: "sinonimler", name: "Sinonimlər", description: "Yaxınmənalı sözlər", icon: "Equal" },
  { id: "antonimler", name: "Antonimlər", description: "Əksmənalı sözlər", icon: "ArrowLeftRight" },
  { id: "dunya_tarixi", name: "Dünya tarixi", description: "Qədim sivilizasiyalar və tarixi faktlar", icon: "Globe" },
  { id: "olkeler", name: "Ölkələr və paytaxtlar", description: "Dövlətlər, paytaxtlar və qitələr", icon: "Flag" },
  { id: "idman", name: "İdman", description: "Olimpiada, futbol və idman növləri", icon: "Trophy" },
  { id: "kino", name: "Kino", description: "Filmlər, rejissorlar və aktyorlar", icon: "Film" },
  { id: "musiqi", name: "Musiqi", description: "Alətlər, muğam və bəstəkarlar", icon: "Music" },
  { id: "elm", name: "Elm", description: "Fizika, kimya, biologiya və astronomiya", icon: "Atom" },
  { id: "texnologiya", name: "Texnologiya", description: "Kompüter, internet və müasir cihazlar", icon: "Cpu" },
  { id: "heyvanlar", name: "Heyvanlar", description: "Vəhşi və ev heyvanları, quşlar", icon: "PawPrint" },
  { id: "bitkiler", name: "Bitkilər", description: "Ağaclar, çiçəklər və meyvələr", icon: "Leaf" },
  { id: "metbex", name: "Milli mətbəx", description: "Azərbaycan yeməkləri və şirniyyatları", icon: "Utensils" },
  { id: "umumi", name: "Ümumi biliklər", description: "Gündəlik həyat və dünya görüşü", icon: "Lightbulb" },
  { id: "mentiq", name: "Məntiq", description: "Anlayışlar, fəlsəfə və məntiqi terminlər", icon: "Brain" },
  { id: "qarisiq", name: "Qarışıq", description: "Müxtəlif mövzulardan seçmə suallar", icon: "Shuffle" },
];

export const CATEGORY_MAP: Record<string, CategoryItem> = Object.fromEntries(
  CATEGORIES.map((c) => [c.id, c])
);
