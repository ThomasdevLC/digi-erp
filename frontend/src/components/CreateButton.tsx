import { Icon } from './Icon'

export const CreateButton = ({ label, onClick }: { label: string; onClick: () => void }) => (
    <button type="button" className="button-accent button-small" onClick={onClick}>
        <Icon name="plus" size={16} />
        {label}
    </button>
)
