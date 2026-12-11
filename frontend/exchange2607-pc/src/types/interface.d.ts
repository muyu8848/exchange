import { RouteRecordName, LocationQueryRaw } from 'vue-router';

export interface MenuRoute {
  path: string;
  title?: string;
  name?: string;
  icon?:
    | string
    | {
        render: () => void;
      };
  redirect?: string;
  children: MenuRoute[];
  meta: any;
}

export type ModeType = 'dark' | 'light';

export type ClassName = { [className: string]: any } | ClassName[] | string;

export type CommonObjType = {
  [key: string]: string | number;
};

export interface TRouterInfo {
  path: string;
  query?: LocationQueryRaw;
  params?: Record<string, unknown>;
  name?: RouteRecordName;
}
