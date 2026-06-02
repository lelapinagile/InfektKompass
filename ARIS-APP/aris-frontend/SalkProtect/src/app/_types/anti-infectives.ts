export interface CategoryRestrictor {
  id: number;
  name: string;
  description: string;
  color: string;
}

export interface Route {
  id: number;
  name?: string;
}

export interface UnitDose {
  id?: number;
  name: string;
  adultDose: string;
  highDose: string;
  comment: string;
  routes?: Route[];
  routeIds?: number[];
  categoryRestrictor?: CategoryRestrictor;
  categoryRestrictorId?: number | null;
}

export interface AntiInfectiveDTO {
  activeIngredient: string;
  unitDoses: UnitDose[];
}

export interface AntiInfective extends AntiInfectiveDTO {
  id: number;
}

export interface AntiInfectiveSearchRequest {
  page: number;
  size: number;
  activeIngredient?: string;
  route?: string;
  unitDose?: string;
  ascending: boolean;
  sortBy?: string;
}
