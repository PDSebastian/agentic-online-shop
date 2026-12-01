export interface Source {
  title: string;
  excerpt: string;
}

export interface AskResponse {
  answer: string;
  sources: Source[];
}
