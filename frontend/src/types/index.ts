export type User = { id: number; name: string; avatarUrl?: string };
export type Bill = {
  id: number;
  title: string;
  category: string;
  paidBy: User;
  groupId: number;
  amount: string;
  expenseDate: string;
  notes: string;
  splitType: string;
  splits: Record<number, string>;
  percentages: Record<number, string>;
};
export type Transfer = { sender: number; receiver: number; amount: string };
export type Group = {
  id: number;
  name: string;
  category: string;
  description: string;
  owner: number;
  archived: boolean;
  members: User[];
  expenses: Bill[];
  payments: {
    id: number;
    sender: User;
    receiver: User;
    amount: string;
    paymentMethod: string;
    settlementDate: string;
    notes: string;
  }[];
  activities: { id: number; description: string; createdAt: string }[];
  balances: Record<number, string>;
  plan: {
    method: string;
    reduced: number;
    original: Transfer[];
    suggestions: Transfer[];
  };
};
export type Friend = {
  id: number;
  person: User;
  email: string;
  status: string;
  incoming: boolean;
};
export type Data = {
  user: User;
  email: string;
  groups: Group[];
  friends: Friend[];
  notifications: { id: number; message: string; read: boolean }[];
};
