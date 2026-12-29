import { IoAddOutline } from 'react-icons/io5';

interface AddIconProps {
  size?: number;
  className?: string;
}

const AddIcon = ({ size, className }: AddIconProps) => {
  return <div className={`flex items-center justify-center ${className || ''}`}><IoAddOutline size={size} /></div>;
};

export default AddIcon;
